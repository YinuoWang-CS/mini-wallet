package com.miniwallet.repository;

import com.miniwallet.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

// 只写接口，不写实现：Spring Data 按方法名自动生成 SQL
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
