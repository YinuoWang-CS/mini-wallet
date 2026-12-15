package com.miniwallet.repository;

import com.miniwallet.domain.EntryDirection;
import com.miniwallet.domain.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    // 一行都没有时 SUM 返回 null，调用方要处理
    @Query("select sum(e.amount) from LedgerEntry e where e.accountId = :accountId and e.direction = :direction")
    BigDecimal sumByAccount(@Param("accountId") Long accountId, @Param("direction") EntryDirection direction);

    @Query("select sum(e.amount) from LedgerEntry e where e.direction = :direction")
    BigDecimal sumAll(@Param("direction") EntryDirection direction);
}
