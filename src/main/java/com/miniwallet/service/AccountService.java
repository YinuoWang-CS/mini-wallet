package com.miniwallet.service;

import com.miniwallet.domain.Account;
import com.miniwallet.domain.EntryDirection;
import com.miniwallet.exception.NotFoundException;
import com.miniwallet.repository.AccountRepository;
import com.miniwallet.repository.LedgerEntryRepository;
import com.miniwallet.repository.WalletTransactionRepository;
import com.miniwallet.service.Dtos.AccountResponse;
import com.miniwallet.service.Dtos.ReconciliationResponse;
import com.miniwallet.service.Dtos.TransactionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class AccountService {  // 开户和查询（不动钱）

    private static final String DEFAULT_CURRENCY = "MYR";

    private final AccountRepository accounts;
    private final WalletTransactionRepository transactions;
    private final LedgerEntryRepository ledger;

    public AccountService(AccountRepository accounts, WalletTransactionRepository transactions,
                          LedgerEntryRepository ledger) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.ledger = ledger;
    }

    @Transactional
    public AccountResponse create(Long userId) {
        return AccountResponse.from(accounts.save(Account.newUserAccount(userId, DEFAULT_CURRENCY)));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> list(Long userId) {
        return accounts.findByUserIdOrderByIdAsc(userId).stream().map(AccountResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse get(Long userId, Long accountId) {
        return AccountResponse.from(owned(userId, accountId));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> history(Long userId, Long accountId) {
        owned(userId, accountId);  // 先确认是自己的账户
        return transactions.findByFromAccountIdOrToAccountIdOrderByIdDesc(accountId, accountId)
                .stream().map(TransactionResponse::from).toList();
    }

    // 对账：余额字段 必须等于 分录里 CREDIT 总和 - DEBIT 总和
    @Transactional(readOnly = true)
    public ReconciliationResponse reconcile(Long userId, Long accountId) {
        Account account = owned(userId, accountId);
        BigDecimal credits = Objects.requireNonNullElse(ledger.sumByAccount(accountId, EntryDirection.CREDIT), BigDecimal.ZERO);
        BigDecimal debits = Objects.requireNonNullElse(ledger.sumByAccount(accountId, EntryDirection.DEBIT), BigDecimal.ZERO);
        BigDecimal ledgerBalance = credits.subtract(debits);
        boolean matches = account.getBalance().compareTo(ledgerBalance) == 0;
        return new ReconciliationResponse(accountId, account.getBalance(), ledgerBalance, matches);
    }

    private Account owned(Long userId, Long accountId) {
        return accounts.findById(accountId)
                .filter(a -> a.isOwnedBy(userId))
                .orElseThrow(() -> new NotFoundException("Account not found: " + accountId));
    }
}
