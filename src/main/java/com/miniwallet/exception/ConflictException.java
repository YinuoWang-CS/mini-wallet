package com.miniwallet.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {  // 409：和已有数据冲突
    public ConflictException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }
}
