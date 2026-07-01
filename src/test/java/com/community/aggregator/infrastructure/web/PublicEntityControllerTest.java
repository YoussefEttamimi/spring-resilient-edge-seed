package com.community.aggregator.infrastructure.web;

import com.community.aggregator.domain.exception.EntityNotFoundException;
import com.community.aggregator.domain.model.InstitutionSummary;
import com.community.aggregator.domain.port.in.AddCommentUseCase;
import com.community.aggregator.domain.port.in.ManageFavoritesUseCase;
import com.community.aggregator.domain.port.in.QueryPublicEntitiesUseCase;
import com.community.aggregator.infrastructure.config.CacheConfig;
import com.community.aggregator.infrastructure.config.WebMvcConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * @WebMvcTest loads only the web layer: controllers, filters, interceptors.
 * No JPA, no services, no external API. Use cases are mocked.
 *
 * Tests cover:
 *  - Happy-path responses
 *  - GlobalExceptionHandler: 404 for not-found, structured ProblemDetail format
 *  - IdempotencyInterceptor: 409 on duplicate Idempotency-Key
 *  - Bean validation: 400 for blank content
 */
@WebMvcTest(controllers = {PublicEntityController.class, CommentController.class})
@Import({CacheConfig.class, WebMvcConfig.class, GlobalExceptionHandler.class})
@DisplayName("PublicEntityController + GlobalExceptionHandler — web layer tests")
class PublicEntityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private QueryPublicEntitiesUseCase queryUseCase;

    @MockBean
    private ManageFavoritesUseCase favoritesUseCase;

    @MockBean
    private AddCommentUseCase addCommentUseCase;

    @Test
    @DisplayName("GET /api/v1/institutions returns 200 with summary list")
    void listAll_returns200() throws Exception {
        when(queryUseCase.listAll()).thenReturn(List.of(
                new InstitutionSummary("post-1", "Hospital A", "group-1", true)
        ));

        mockMvc.perform(get("/api/v1/institutions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].externalId").value("post-1"))
                .andExpect(jsonPath("$[0].favorite").value(true));
    }

    @Test
    @DisplayName("GET /api/v1/institutions/{id} returns 404 ProblemDetail when not found")
    void getById_notFound_returns404ProblemDetail() throws Exception {
        when(queryUseCase.getByExternalId("post-999"))
                .thenThrow(new EntityNotFoundException("post-999"));

        mockMvc.perform(get("/api/v1/institutions/post-999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Entity not found"))
                .andExpect(jsonPath("$.detail").value("Institution not found with externalId: post-999"));
    }

    @Test
    @DisplayName("POST /api/v1/institutions/{id}/comments with duplicate Idempotency-Key returns 409")
    void addComment_duplicateIdempotencyKey_returns409() throws Exception {
        when(addCommentUseCase.addComment(anyString(), anyString(), anyString()))
                .thenReturn(new com.community.aggregator.domain.model.Comment(
                        1L, "post-1", "Great!", "Alice", null));

        String requestBody = """
                {"content":"Great!","author":"Alice"}
                """;

        // First call — should succeed (201)
        mockMvc.perform(post("/api/v1/institutions/post-1/comments")
                        .header("Idempotency-Key", "unique-key-abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        // Second call with same key — interceptor must return 409
        mockMvc.perform(post("/api/v1/institutions/post-1/comments")
                        .header("Idempotency-Key", "unique-key-abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate request"));
    }

    @Test
    @DisplayName("POST /api/v1/institutions/{id}/comments with blank content returns 400 validation error")
    void addComment_blankContent_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/institutions/post-1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"","author":"Alice"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.violations.content").exists());
    }
}
