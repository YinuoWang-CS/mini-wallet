package com.miniwallet.exception;

import org.springframework.http.HttpStatus;

public class InsufficientBalanceException extends ApiException {  // 422：请求格式没错，但余额不够
    public InsufficientBalanceException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_BALANCE", message);
    }
}
