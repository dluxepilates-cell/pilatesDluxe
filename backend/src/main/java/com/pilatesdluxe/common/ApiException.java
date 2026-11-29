package com.pilatesdluxe.common;

import org.springframework.http.HttpStatus;

// CHANGE: base runtime exception carrying an HTTP status; services throw these, handler maps to JSON
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
