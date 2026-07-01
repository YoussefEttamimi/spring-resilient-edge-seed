package com.community.aggregator.domain.exception;

public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException(String idempotencyKey) {
        super("Request with Idempotency-Key '" + idempotencyKey + "' was already processed");
    }
}
