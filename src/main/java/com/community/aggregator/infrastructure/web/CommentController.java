package com.community.aggregator.infrastructure.web;

import com.community.aggregator.domain.port.in.AddCommentUseCase;
import com.community.aggregator.infrastructure.web.dto.CommentRequest;
import com.community.aggregator.infrastructure.web.dto.CommentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/institutions")
@Tag(name = "Comments", description = "Add notes to public institutions")
public class CommentController {

    private final AddCommentUseCase addCommentUseCase;

    public CommentController(AddCommentUseCase addCommentUseCase) {
        this.addCommentUseCase = addCommentUseCase;
    }

    @PostMapping("/{externalId}/comments")
    @Operation(summary = "Add a comment. Use Idempotency-Key header to prevent duplicate comments on retry.")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable String externalId,
            @Valid @RequestBody CommentRequest request) {
        CommentResponse saved = CommentResponse.from(
                addCommentUseCase.addComment(externalId, request.content(), request.author())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
