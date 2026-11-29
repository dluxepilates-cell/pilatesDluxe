package com.pilatesdluxe.common;

import org.springframework.http.HttpStatus;

// CHANGE: 409 - conflicts like duplicate email, slot full, double booking, plan still referenced
public class ConflictException extends ApiException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
