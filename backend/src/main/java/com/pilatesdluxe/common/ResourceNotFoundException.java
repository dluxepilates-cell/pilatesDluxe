package com.pilatesdluxe.common;

import org.springframework.http.HttpStatus;

// CHANGE: 404 - referenced resource does not exist
public class ResourceNotFoundException extends ApiException {
    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
