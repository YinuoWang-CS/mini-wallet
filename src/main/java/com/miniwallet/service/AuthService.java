package com.miniwallet.service;

import com.miniwallet.domain.User;
import com.miniwallet.exception.ConflictException;
import com.miniwallet.exception.UnauthorizedException;
import com.miniwallet.repository.UserRepository;
import com.miniwallet.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // 构造方法注入：Spring 自动把需要的对象传进来
    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public Long register(String email, String password) {
        String normalized = normalize(email);
        if (users.existsByEmail(normalized)) {
            throw new ConflictException("EMAIL_TAKEN", "Email already registered");
        }
        User user = users.save(new User(normalized, passwordEncoder.encode(password)));
        return user.getId();
    }

    @Transactional(readOnly = true)
    public String login(String email, String password) {
        User user = users.findByEmail(normalize(email))
                .filter(u -> passwordEncoder.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Wrong email or password"));  // 不说是哪个错
        return jwtService.issue(user.getId());
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
