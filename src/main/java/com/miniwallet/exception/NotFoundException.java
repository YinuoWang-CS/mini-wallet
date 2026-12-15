package com.miniwallet.exception;

import org.springframework.http.HttpStatus;

public class NotFoundException extends ApiException {  // 404：找不到，或者不是你的（不告诉对方到底是哪种）
    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }
}
