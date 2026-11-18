package com.entitykart.monolith.exception;

public class IdempotencyValidationException extends RuntimeException {
    public IdempotencyValidationException(String message) {
        super(message);
    }
}
