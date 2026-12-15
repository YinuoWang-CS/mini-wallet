package com.miniwallet.domain;

import com.miniwallet.exception.InsufficientBalanceException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;  // 系统账户没有主人，所以是 Long（可以为 null），不是 long

    @Enumerated(EnumType.STRING)  // 数据库里存 "USER" / "SYSTEM" 文字，而不是 0 / 1
    @Column(name = "account_type", nullable = false)
    private AccountType type;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;  // 钱用 BigDecimal

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Account() {
    }

    private Account(Long userId, AccountType type, String currency) {
        this.userId = userId;
        this.type = type;
        this.currency = currency;
        this.balance = new BigDecimal("0.00");  // 余额从 0 开始，不让外面传
        this.createdAt = LocalDateTime.now();
    }

    public static Account newUserAccount(Long userId, String currency) {  // 静态工厂方法：只能这样开用户账户
        return new Account(userId, AccountType.USER, currency);
    }

    public boolean isOwnedBy(Long uid) {  // 只有用户账户才有主人
        return type == AccountType.USER && Objects.equals(userId, uid);
    }

    public void credit(BigDecimal amount) {  // 钱进来
        balance = balance.add(amount);        // add 不改原值，必须赋回
    }

    public void debit(BigDecimal amount) {   // 钱出去：先检查，后扣钱
        if (type == AccountType.USER && balance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance: balance " + balance + ", requested " + amount);
        }
        balance = balance.subtract(amount);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public AccountType getType() { return type; }
    public String getCurrency() { return currency; }
    public BigDecimal getBalance() { return balance; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
