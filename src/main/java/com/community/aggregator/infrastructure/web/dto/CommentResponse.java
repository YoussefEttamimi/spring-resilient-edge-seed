package com.community.aggregator.infrastructure.web.dto;

import com.community.aggregator.domain.model.Comment;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        String content,
        String author,
        LocalDateTime createdAt
) {
    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.id(),
                comment.content(),
                comment.author(),
                comment.createdAt()
        );
    }
}
