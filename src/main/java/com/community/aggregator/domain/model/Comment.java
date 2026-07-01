package com.community.aggregator.domain.model;

import java.time.LocalDateTime;

/**
 * Immutable domain record for a user comment attached to a public institution.
 * Records are ideal here: no identity mutation needed post-creation.
 */
public record Comment(
        Long id,
        String institutionExternalId,
        String content,
        String author,
        LocalDateTime createdAt
) {}
