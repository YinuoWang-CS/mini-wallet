package com.miniwallet;

import com.miniwallet.domain.EntryDirection;
import com.miniwallet.repository.LedgerEntryRepository;
import com.miniwallet.service.AccountService;
import com.miniwallet.service.AuthService;
import com.miniwallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 8 个线程同时互相转账 100 次：钱不能多也不能少，也不能死锁
@SpringBootTest
class ConcurrentTransferTest {

    @Autowired
    AuthService auth;
    @Autowired
    AccountService accounts;
    @Autowired
    WalletService wallet;
    @Autowired
    LedgerEntryRepository ledger;

    @Test
    void concurrentTransfersKeepMoneyConsistent() throws Exception {
        Long userId = auth.register(UUID.randomUUID() + "@test.com", "password123");
        Long a = accounts.create(userId).id();
        Long b = accounts.create(userId).id();
        wallet.deposit(userId, a, new BigDecimal("1000"), "seed-a");
        wallet.deposit(userId, b, new BigDecimal("1000"), "seed-b");

        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<?>> results = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            final int n = i;
            boolean aToB = n % 2 == 0;  // 一半 A→B，一半 B→A，最容易产生死锁的情况
            results.add(pool.submit(() -> wallet.transfer(userId, aToB ? a : b, aToB ? b : a,
                    new BigDecimal("10"), "t-" + n)));
        }
        for (Future<?> f : results) {
            f.get(30, TimeUnit.SECONDS);  // 有任何一笔失败，这里会抛异常，测试失败
        }
        pool.shutdown();

        BigDecimal total = accounts.get(userId, a).balance().add(accounts.get(userId, b).balance());
        assertEquals(0, total.compareTo(new BigDecimal("2000")));
        assertTrue(accounts.reconcile(userId, a).matches());
        assertTrue(accounts.reconcile(userId, b).matches());
        // 整个系统：所有 DEBIT 之和 = 所有 CREDIT 之和
        assertEquals(0, ledger.sumAll(EntryDirection.DEBIT).compareTo(ledger.sumAll(EntryDirection.CREDIT)));
    }
}
