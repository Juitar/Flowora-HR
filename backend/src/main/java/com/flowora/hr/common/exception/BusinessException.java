package com.flowora.hr.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;
    private final HttpStatus status;
    private final Object data;

    public BusinessException(int code, String message) {
        this(code, message, HttpStatus.OK);
    }

    public BusinessException(int code, String message, HttpStatus status) {
        this(code, message, status, null);
    }

    public BusinessException(int code, String message, HttpStatus status, Object data) {
        super(message);
        this.code = code;
        this.status = status;
        this.data = data;
    }

}
