package com.community.aggregator.infrastructure.external.dto;

/**
 * Raw DTO from the external public-data API (JSONPlaceholder /posts by default).
 * Kept in infrastructure — the domain model never depends on this shape.
 */
public record ExternalInstitutionDto(
        Integer id,
        String title,
        String body,
        Integer userId
) {}
