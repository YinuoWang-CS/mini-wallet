package com.miniwallet.repository;

import com.miniwallet.domain.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    Optional<WalletTransaction> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);
    List<WalletTransaction> findByFromAccountIdOrToAccountIdOrderByIdDesc(Long fromAccountId, Long toAccountId);
}
