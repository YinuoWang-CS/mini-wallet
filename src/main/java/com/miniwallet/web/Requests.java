package com.miniwallet.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// 前端发来的 JSON 请求体，带校验注解
public final class Requests {

    private Requests() {
    }

    public record RegisterRequest(@NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record AmountRequest(@NotNull BigDecimal amount) {
    }

    public record TransferRequest(@NotNull Long fromAccountId, @NotNull Long toAccountId,
                                  @NotNull BigDecimal amount) {
    }

    public record RegisterResponse(Long userId) {
    }

    public record TokenResponse(String token) {
    }
}
