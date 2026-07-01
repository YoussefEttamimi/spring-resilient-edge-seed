package com.community.aggregator.domain.exception;

public class EntityNotFoundException extends RuntimeException {

    public EntityNotFoundException(String externalId) {
        super("Institution not found with externalId: " + externalId);
    }
}
