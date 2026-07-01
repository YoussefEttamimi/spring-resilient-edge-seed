package com.community.aggregator.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank(message = "content must not be blank")
        @Size(max = 2000, message = "content must not exceed 2000 characters")
        String content,

        @NotBlank(message = "author must not be blank")
        @Size(max = 255, message = "author must not exceed 255 characters")
        String author
) {}
