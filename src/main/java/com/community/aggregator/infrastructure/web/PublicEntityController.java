package com.community.aggregator.infrastructure.web;

import com.community.aggregator.domain.port.in.ManageFavoritesUseCase;
import com.community.aggregator.domain.port.in.QueryPublicEntitiesUseCase;
import com.community.aggregator.infrastructure.web.dto.InstitutionResponse;
import com.community.aggregator.infrastructure.web.dto.InstitutionSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/institutions")
@Tag(name = "Institutions", description = "Query public institutions and manage favorites")
public class PublicEntityController {

    private final QueryPublicEntitiesUseCase queryUseCase;
    private final ManageFavoritesUseCase favoritesUseCase;

    public PublicEntityController(QueryPublicEntitiesUseCase queryUseCase,
                                   ManageFavoritesUseCase favoritesUseCase) {
        this.queryUseCase = queryUseCase;
        this.favoritesUseCase = favoritesUseCase;
    }

    @GetMapping
    @Operation(summary = "List all institutions (from external API + local favorite status)")
    public ResponseEntity<List<InstitutionSummaryResponse>> listAll() {
        List<InstitutionSummaryResponse> result = queryUseCase.listAll()
                .stream()
                .map(InstitutionSummaryResponse::from)
                .toList();
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{externalId}")
    @Operation(summary = "Get a single institution with its local comments")
    public ResponseEntity<InstitutionResponse> getById(
            @PathVariable @Parameter(description = "External ID, e.g. post-1") String externalId) {
        return ResponseEntity.ok(InstitutionResponse.from(queryUseCase.getByExternalId(externalId)));
    }

    @PostMapping("/{externalId}/favorites")
    @Operation(summary = "Toggle favorite flag. Include Idempotency-Key header to prevent double-toggle on retry.")
    public ResponseEntity<InstitutionResponse> toggleFavorite(
            @PathVariable String externalId) {
        return ResponseEntity.ok(InstitutionResponse.from(favoritesUseCase.toggleFavorite(externalId)));
    }
}
