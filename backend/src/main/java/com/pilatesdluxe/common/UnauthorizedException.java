package com.pilatesdluxe.common;

import org.springframework.http.HttpStatus;

// CHANGE: 401 - bad credentials or invalid/expired refresh token
public class UnauthorizedException extends ApiException {
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
