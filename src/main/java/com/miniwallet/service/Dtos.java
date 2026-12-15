package com.miniwallet.service;

import com.miniwallet.domain.Account;
import com.miniwallet.domain.TransactionType;
import com.miniwallet.domain.WalletTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// 返回给前端的数据（DTO）：只放前端需要的字段，不直接把数据库实体交出去
public final class Dtos {

    private Dtos() {
    }

    public record AccountResponse(Long id, String currency, BigDecimal balance, LocalDateTime createdAt) {
        public static AccountResponse from(Account a) {
            return new AccountResponse(a.getId(), a.getCurrency(), a.getBalance(), a.getCreatedAt());
        }
    }

    public record TransactionResponse(Long id, TransactionType type, Long fromAccountId, Long toAccountId,
                                      BigDecimal amount, LocalDateTime createdAt) {
        public static TransactionResponse from(WalletTransaction t) {
            return new TransactionResponse(t.getId(), t.getType(), t.getFromAccountId(), t.getToAccountId(),
                    t.getAmount(), t.getCreatedAt());
        }
    }

    public record ReconciliationResponse(Long accountId, BigDecimal balance, BigDecimal ledgerBalance,
                                         boolean matches) {
    }
}
