package com.quillstack.exception;

import org.springframework.http.HttpStatus;

public class AppException extends RuntimeException {
    public final HttpStatus status;
    public final String code;

    public AppException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
