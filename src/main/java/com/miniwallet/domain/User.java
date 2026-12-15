package com.miniwallet.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity                    // 这个类对应数据库的一张表
@Table(name = "users")     // 表名
public class User {

    @Id                                                   // 主键
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // 数据库自增
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)    // 只存加密后的密码，不存明文
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected User() {  // JPA 规定必须有一个无参构造方法，protected 防止外面乱用
    }

    public User(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
