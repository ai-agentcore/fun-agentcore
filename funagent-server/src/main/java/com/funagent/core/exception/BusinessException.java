package com.funagent.core.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final String message;

    public BusinessException(ErrorCode errorCode, Object... args) {
        super(errorCode.getMessage(args));
        this.status = errorCode.getStatus();
        this.code = errorCode.name();
        this.message = errorCode.getMessage(args);
    }

    public BusinessException(ErrorCode errorCode, Throwable cause, Object... args) {
        super(errorCode.getMessage(args), cause);
        this.status = errorCode.getStatus();
        this.code = errorCode.name();
        this.message = errorCode.getMessage(args);
    }
}
