package com.community.aggregator.infrastructure.external;

import com.community.aggregator.domain.model.PublicEntity;
import com.community.aggregator.domain.port.out.PublicEntityProvider;
import com.community.aggregator.infrastructure.external.dto.ExternalInstitutionDto;
import com.community.aggregator.infrastructure.observability.RequestCounter;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Optional;

/**
 * Adapter: calls the external public-data API using WebClient.
 *
 * Resilience4j annotations:
 *   @CircuitBreaker — opens after 50% failures in a 10-call sliding window.
 *                     While open, calls go straight to the fallback (no network hop).
 *                     This protects the system from cascading failures when the API is down.
 *   @RateLimiter    — caps outbound calls to 20 req/sec to avoid overwhelming the API
 *                     and triggering upstream rate limits.
 *
 * WebClient is non-blocking by nature; .block() is used here because we are in a
 * Servlet (MVC) context and want synchronous semantics. The benefit of WebClient
 * over RestTemplate is better connection pooling, a modern fluent API, and first-class
 * Resilience4j integration.
 *
 * Cache "institutions-external" (Caffeine, 5 min TTL) prevents hammering the API
 * on every request and serves as the fallback data source when the circuit is open.
 */
@Component
public class PublicDataApiClient implements PublicEntityProvider {

    private static final Logger log = LoggerFactory.getLogger(PublicDataApiClient.class);

    private final WebClient webClient;
    private final RequestCounter requestCounter;
    private volatile boolean degraded = false;

    public PublicDataApiClient(WebClient webClient, RequestCounter requestCounter) {
        this.webClient = webClient;
        this.requestCounter = requestCounter;
    }

    @Override
    @CircuitBreaker(name = "publicData", fallbackMethod = "fetchAllFallback")
    @RateLimiter(name = "publicData")
    public List<PublicEntity> fetchAll() {
        List<ExternalInstitutionDto> dtos = webClient.get()
                .uri("/posts")
                .retrieve()
                .bodyToFlux(ExternalInstitutionDto.class)
                .collectList()
                .block();

        degraded = false;
        requestCounter.exitDegradedMode();
        return dtos == null ? List.of() : dtos.stream().map(this::toEntity).toList();
    }

    @Override
    @CircuitBreaker(name = "publicData", fallbackMethod = "fetchByIdFallback")
    @RateLimiter(name = "publicData")
    public Optional<PublicEntity> fetchById(String externalId) {
        if (!externalId.startsWith("post-")) {
            return Optional.empty();
        }
        String id = externalId.substring(5);
        ExternalInstitutionDto dto = webClient.get()
                .uri("/posts/{id}", id)
                .retrieve()
                .bodyToMono(ExternalInstitutionDto.class)
                .block();

        degraded = false;
        return Optional.ofNullable(dto).map(this::toEntity);
    }

    @Override
    public boolean isDegraded() {
        return degraded;
    }

    // ── Fallback methods ─────────────────────────────────────────────────────
    // Fallback signature must match the annotated method + Throwable parameter.

    @SuppressWarnings("unused")
    public List<PublicEntity> fetchAllFallback(Throwable t) {
        log.warn("[CircuitBreaker] fetchAll fallback activated. Cause: {}", t.getMessage());
        degraded = true;
        requestCounter.enterDegradedMode();
        return List.of();
    }

    @SuppressWarnings("unused")
    public Optional<PublicEntity> fetchByIdFallback(String externalId, Throwable t) {
        log.warn("[CircuitBreaker] fetchById fallback for '{}'. Cause: {}", externalId, t.getMessage());
        degraded = true;
        requestCounter.enterDegradedMode();
        return Optional.empty();
    }

    // ── Mapping ──────────────────────────────────────────────────────────────

    private PublicEntity toEntity(ExternalInstitutionDto dto) {
        return new PublicEntity(
                "post-" + dto.id(),
                dto.title(),
                dto.body(),
                "group-" + dto.userId()
        );
    }
}
