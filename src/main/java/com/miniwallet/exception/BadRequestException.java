package com.miniwallet.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends ApiException {  // 400：传进来的值不合法
    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }
}
