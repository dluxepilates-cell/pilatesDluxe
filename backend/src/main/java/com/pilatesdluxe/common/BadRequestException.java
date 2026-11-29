package com.pilatesdluxe.common;

import org.springframework.http.HttpStatus;

// CHANGE: 400 - semantic rule violations (e.g. booking a full slot, no active credits)
public class BadRequestException extends ApiException {
    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
