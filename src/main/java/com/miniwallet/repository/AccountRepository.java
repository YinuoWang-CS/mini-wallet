package com.miniwallet.repository;

import com.miniwallet.domain.Account;
import com.miniwallet.domain.AccountType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    // SELECT ... FOR UPDATE：锁住这一行，别的事务要改它必须等我提交
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);

    List<Account> findByUserIdOrderByIdAsc(Long userId);

    // 只查 id，不把整个账户加载进来
    @Query("select a.id from Account a where a.type = :type")
    Optional<Long> findIdByType(@Param("type") AccountType type);
}
