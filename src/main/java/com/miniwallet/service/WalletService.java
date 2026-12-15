package com.miniwallet.service;

import com.miniwallet.domain.Account;
import com.miniwallet.domain.AccountType;
import com.miniwallet.domain.EntryDirection;
import com.miniwallet.domain.LedgerEntry;
import com.miniwallet.domain.TransactionType;
import com.miniwallet.domain.WalletTransaction;
import com.miniwallet.exception.BadRequestException;
import com.miniwallet.exception.ConflictException;
import com.miniwallet.exception.NotFoundException;
import com.miniwallet.repository.AccountRepository;
import com.miniwallet.repository.LedgerEntryRepository;
import com.miniwallet.repository.WalletTransactionRepository;
import com.miniwallet.service.Dtos.TransactionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * 所有"动钱"的操作都在这里。每个方法都遵守同样的顺序：
 * 1. 检查参数（金额、幂等键）
 * 2. 幂等：这个请求以前成功过吗？成功过就直接返回上次的结果
 * 3. 按 id 从小到大锁住要改的账户（防并发、防死锁）
 * 4. 锁住之后再检查归属和余额（先检查，后改钱）
 * 5. 改余额 + 写一条交易 + 写两条分录，全部在一个数据库事务里
 */
@Service
public class WalletService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");

    private final AccountRepository accounts;
    private final WalletTransactionRepository transactions;
    private final LedgerEntryRepository ledger;

    public WalletService(AccountRepository accounts, WalletTransactionRepository transactions,
                         LedgerEntryRepository ledger) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.ledger = ledger;
    }

    @Transactional  // 方法里任何一步抛异常，整个方法做的所有数据库修改全部撤销
    public TransactionResponse deposit(Long userId, Long accountId, BigDecimal rawAmount, String idempotencyKey) {
        BigDecimal amount = normalizeAmount(rawAmount);
        String key = checkKey(idempotencyKey);

        Optional<WalletTransaction> replay = findReplay(userId, key, TransactionType.DEPOSIT, null, accountId, amount);
        if (replay.isPresent()) {
            return TransactionResponse.from(replay.get());
        }

        Long systemId = systemAccountId();
        Map<Long, Account> locked = lockInIdOrder(accountId, systemId);
        Account account = requireOwned(locked.get(accountId), userId);
        Account system = locked.get(systemId);

        system.debit(amount);    // 钱从外面（系统账户）出来
        account.credit(amount);  // 进入用户钱包
        return record(userId, key, TransactionType.DEPOSIT, null, accountId, amount, system, account);
    }

    @Transactional
    public TransactionResponse withdraw(Long userId, Long accountId, BigDecimal rawAmount, String idempotencyKey) {
        BigDecimal amount = normalizeAmount(rawAmount);
        String key = checkKey(idempotencyKey);

        Optional<WalletTransaction> replay = findReplay(userId, key, TransactionType.WITHDRAW, accountId, null, amount);
        if (replay.isPresent()) {
            return TransactionResponse.from(replay.get());
        }

        Long systemId = systemAccountId();
        Map<Long, Account> locked = lockInIdOrder(accountId, systemId);
        Account account = requireOwned(locked.get(accountId), userId);
        Account system = locked.get(systemId);

        account.debit(amount);  // 余额不够会抛 InsufficientBalanceException，事务回滚
        system.credit(amount);
        return record(userId, key, TransactionType.WITHDRAW, accountId, null, amount, account, system);
    }

    @Transactional
    public TransactionResponse transfer(Long userId, Long fromId, Long toId, BigDecimal rawAmount,
                                        String idempotencyKey) {
        BigDecimal amount = normalizeAmount(rawAmount);
        String key = checkKey(idempotencyKey);
        if (fromId == null || toId == null || fromId.equals(toId)) {
            throw new BadRequestException("fromAccountId and toAccountId must be two different accounts");
        }

        Optional<WalletTransaction> replay = findReplay(userId, key, TransactionType.TRANSFER, fromId, toId, amount);
        if (replay.isPresent()) {
            return TransactionResponse.from(replay.get());
        }

        Map<Long, Account> locked = lockInIdOrder(fromId, toId);
        Account from = requireOwned(locked.get(fromId), userId);  // 转出账户必须是自己的
        Account to = locked.get(toId);
        if (to.getType() != AccountType.USER) {                    // 可以转给别人，但不能转给系统账户
            throw new NotFoundException("Account not found: " + toId);
        }
        if (!from.getCurrency().equals(to.getCurrency())) {
            throw new BadRequestException("Currency mismatch");
        }

        from.debit(amount);
        to.credit(amount);
        return record(userId, key, TransactionType.TRANSFER, fromId, toId, amount, from, to);
    }

    // ---------- 下面是内部小工具 ----------

    /** 写一条交易 + 两条分录（复式记账：一出一进，金额相等）。 */
    private TransactionResponse record(Long userId, String key, TransactionType type, Long fromId, Long toId,
                                       BigDecimal amount, Account debitAccount, Account creditAccount) {
        // saveAndFlush：马上写进数据库，如果幂等键重复，唯一约束会在这里报错
        WalletTransaction tx = transactions.saveAndFlush(
                new WalletTransaction(userId, key, type, fromId, toId, amount));
        ledger.save(new LedgerEntry(tx.getId(), debitAccount.getId(), EntryDirection.DEBIT, amount));
        ledger.save(new LedgerEntry(tx.getId(), creditAccount.getId(), EntryDirection.CREDIT, amount));
        return TransactionResponse.from(tx);
    }

    /** 同一个幂等键：内容相同就返回上次结果；内容不同就报冲突。 */
    private Optional<WalletTransaction> findReplay(Long userId, String key, TransactionType type,
                                                   Long fromId, Long toId, BigDecimal amount) {
        Optional<WalletTransaction> existing = transactions.findByUserIdAndIdempotencyKey(userId, key);
        if (existing.isPresent() && !existing.get().sameRequestAs(type, fromId, toId, amount)) {
            throw new ConflictException("IDEMPOTENCY_KEY_REUSED",
                    "This Idempotency-Key was already used for a different request");
        }
        return existing;
    }

    /**
     * 按 id 从小到大加锁。
     * 如果 A 转 B 先锁 A、B 转 A 先锁 B，两个请求会互相等待（死锁）。
     * 统一从小到大锁，就不会互相等。
     * 注意：锁之前不能先把账户查出来，否则拿到的可能是旧余额。
     */
    private Map<Long, Account> lockInIdOrder(Long... ids) {
        Map<Long, Account> locked = new TreeMap<>();
        for (Long id : ids) {
            locked.put(id, null);  // TreeMap 自动按 id 排序，也自动去重
        }
        for (Long id : locked.keySet()) {
            Account account = accounts.findByIdForUpdate(id)
                    .orElseThrow(() -> new NotFoundException("Account not found: " + id));
            locked.put(id, account);
        }
        return locked;
    }

    private Account requireOwned(Account account, Long userId) {
        if (account == null || !account.isOwnedBy(userId)) {
            throw new NotFoundException("Account not found");  // 不是你的账户也说"找不到"，不泄露信息
        }
        return account;
    }

    private Long systemAccountId() {
        return accounts.findIdByType(AccountType.SYSTEM)
                .orElseThrow(() -> new IllegalStateException("System account missing"));
    }

    private BigDecimal normalizeAmount(BigDecimal raw) {
        if (raw == null || raw.signum() <= 0) {
            throw new BadRequestException("Amount must be greater than 0");
        }
        if (raw.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("Amount can have at most 2 decimal places");
        }
        if (raw.compareTo(MAX_AMOUNT) > 0) {
            throw new BadRequestException("Amount must not exceed " + MAX_AMOUNT);
        }
        return raw.setScale(2);  // 统一成两位小数：100 -> 100.00
    }

    private String checkKey(String key) {
        if (key == null || key.isBlank() || key.length() > 64) {
            throw new BadRequestException("Idempotency-Key header is required (1-64 characters)");
        }
        return key;
    }
}
