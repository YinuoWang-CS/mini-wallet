package com.miniwallet.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "transactions")
public class WalletTransaction {  // 不叫 Transaction，避免和 @Transactional 等名字混淆

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "idempotency_key", nullable = false, length = 64)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "tx_type", nullable = false)
    private TransactionType type;

    @Column(name = "from_account_id")
    private Long fromAccountId;  // 存款时为 null

    @Column(name = "to_account_id")
    private Long toAccountId;    // 取款时为 null

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected WalletTransaction() {
    }

    public WalletTransaction(Long userId, String idempotencyKey, TransactionType type,
                             Long fromAccountId, Long toAccountId, BigDecimal amount) {
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.type = type;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.createdAt = LocalDateTime.now();
    }

    // 同一个幂等键再次提交时，内容必须和第一次一模一样
    public boolean sameRequestAs(TransactionType otherType, Long otherFrom, Long otherTo, BigDecimal otherAmount) {
        return type == otherType
                && Objects.equals(fromAccountId, otherFrom)
                && Objects.equals(toAccountId, otherTo)
                && amount.compareTo(otherAmount) == 0;  // 金额比较用 compareTo
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public TransactionType getType() { return type; }
    public Long getFromAccountId() { return fromAccountId; }
    public Long getToAccountId() { return toAccountId; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
