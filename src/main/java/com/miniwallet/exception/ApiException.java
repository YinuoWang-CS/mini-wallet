package com.miniwallet.exception;

import org.springframework.http.HttpStatus;

// 所有业务异常的父类：带一个 HTTP 状态码和一个错误代码，统一转换成给前端的错误响应
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
}
