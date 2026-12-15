package com.miniwallet.web;

import com.miniwallet.service.AuthService;
import com.miniwallet.web.Requests.LoginRequest;
import com.miniwallet.web.Requests.RegisterRequest;
import com.miniwallet.web.Requests.RegisterResponse;
import com.miniwallet.web.Requests.TokenResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController                 // 这个类处理 HTTP 请求，返回 JSON
@RequestMapping("/api/auth")    // 所有路径都以 /api/auth 开头
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)  // 成功返回 201
    public RegisterResponse register(@Valid @RequestBody RegisterRequest req) {
        return new RegisterResponse(authService.register(req.email(), req.password()));
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        return new TokenResponse(authService.login(req.email(), req.password()));
    }
}
