package com.miniwallet.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends ApiException {  // 401：账号或密码错
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
    }
}
