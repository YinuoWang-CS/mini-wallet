package com.miniwallet.exception;

// record：只装数据的简洁类，自动生成构造方法、getter、equals、hashCode、toString
public record ErrorResponse(String code, String message) {
}
