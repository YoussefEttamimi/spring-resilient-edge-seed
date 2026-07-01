package com.community.aggregator.infrastructure.web.dto;

import com.community.aggregator.domain.model.PublicEntity;

import java.util.List;

public record InstitutionResponse(
        String externalId,
        String name,
        String description,
        String category,
        boolean favorite,
        List<CommentResponse> comments
) {
    public static InstitutionResponse from(PublicEntity entity) {
        List<CommentResponse> commentResponses = entity.getComments()
                .stream()
                .map(CommentResponse::from)
                .toList();
        return new InstitutionResponse(
                entity.getExternalId(),
                entity.getName(),
                entity.getDescription(),
                entity.getCategory(),
                entity.isFavorite(),
                commentResponses
        );
    }
}
