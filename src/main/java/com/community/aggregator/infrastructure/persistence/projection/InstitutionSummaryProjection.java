package com.community.aggregator.infrastructure.persistence.projection;

/**
 * Spring Data DTO projection — only fetches summary columns.
 *
 * This avoids loading the description, timestamps, and (critically) the comments
 * collection for every row when building a list view. Without this projection,
 * a LAZY comments collection accessed inside a loop would trigger N+1 queries.
 */
public interface InstitutionSummaryProjection {

    String getExternalId();

    String getName();

    String getCategory();

    boolean isFavorite();
}
