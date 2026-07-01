package com.community.aggregator.infrastructure.external;

import com.community.aggregator.domain.model.PublicEntity;
import com.community.aggregator.infrastructure.config.WebClientConfig;
import com.community.aggregator.infrastructure.observability.RequestCounter;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Optional;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for the Circuit Breaker + fallback behavior.
 *
 * WireMock simulates the external API: we can make it return errors at will,
 * observe the circuit opening, and verify the fallback is called.
 *
 * Key concepts demonstrated:
 *   - CLOSED state: normal calls succeed.
 *   - OPEN state: circuit opens after enough failures; calls go straight to fallback.
 *   - Fallback: returns empty list instead of propagating the exception.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@DisplayName("PublicDataApiClient — Circuit Breaker and Rate Limiter")
class PublicDataApiClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void overrideBaseUrl(DynamicPropertyRegistry registry) {
        registry.add("app.public-data.base-url", wireMock::baseUrl);
    }

    @Autowired
    private PublicDataApiClient apiClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void resetCircuitBreaker() {
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("publicData");
        cb.reset();
        wireMock.resetAll();
    }

    @Test
    @DisplayName("fetchAll returns entities when API is healthy")
    void fetchAll_healthyApi_returnsEntities() {
        wireMock.stubFor(get(urlEqualTo("/posts"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [{"id":1,"title":"Hospital A","body":"Description","userId":1},
                                 {"id":2,"title":"School B","body":"Description","userId":1}]
                                """)));

        List<PublicEntity> result = apiClient.fetchAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getExternalId()).isEqualTo("post-1");
        assertThat(result.get(0).getName()).isEqualTo("Hospital A");
    }

    @Test
    @DisplayName("fetchById returns empty Optional when API returns 500 (fallback activated)")
    void fetchById_apiError_fallbackReturnsEmpty() {
        wireMock.stubFor(get(urlPathMatching("/posts/.*"))
                .willReturn(aResponse().withStatus(500)));

        // Force circuit to open: test profile uses minimumNumberOfCalls=2, failureRate=50%
        // After 2 failures, the CB opens
        apiClient.fetchById("post-1");
        apiClient.fetchById("post-1");

        Optional<PublicEntity> result = apiClient.fetchById("post-1");

        // Fallback returns Optional.empty()
        assertThat(result).isEmpty();
        assertThat(apiClient.isDegraded()).isTrue();
    }

    @Test
    @DisplayName("fetchAll returns empty list on fallback (circuit open)")
    void fetchAll_circuitOpen_returnsEmptyList() {
        wireMock.stubFor(get(urlEqualTo("/posts"))
                .willReturn(aResponse().withStatus(503)));

        // Trigger enough failures to open the circuit (minimumNumberOfCalls=2 in test profile)
        apiClient.fetchAll();
        apiClient.fetchAll();

        List<PublicEntity> result = apiClient.fetchAll();

        // Circuit is OPEN → fallback → empty list, no network call
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("fetchById returns empty for non-post externalId format")
    void fetchById_invalidFormat_returnsEmpty() {
        Optional<PublicEntity> result = apiClient.fetchById("unknown-format");
        assertThat(result).isEmpty();
        wireMock.verify(0, anyRequestedFor(anyUrl()));
    }
}
