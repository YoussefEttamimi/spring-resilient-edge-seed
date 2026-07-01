package com.community.aggregator.infrastructure.web.dto;

import com.community.aggregator.domain.model.InstitutionSummary;

public record InstitutionSummaryResponse(
        String externalId,
        String name,
        String category,
        boolean favorite
) {
    public static InstitutionSummaryResponse from(InstitutionSummary summary) {
        return new InstitutionSummaryResponse(
                summary.externalId(),
                summary.name(),
                summary.category(),
                summary.favorite()
        );
    }
}
