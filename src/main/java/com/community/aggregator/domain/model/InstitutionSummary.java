package com.community.aggregator.domain.model;

/**
 * Lightweight projection used for list endpoints.
 * Avoids loading comments (avoids N+1) and heavy description fields.
 */
public record InstitutionSummary(
        String externalId,
        String name,
        String category,
        boolean favorite
) {}
