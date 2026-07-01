package com.community.aggregator.infrastructure.web;

import com.community.aggregator.domain.exception.IdempotencyConflictException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Enforces idempotency for POST requests that include an "Idempotency-Key" header.
 *
 * Why idempotency matters: in unreliable networks, clients retry failed requests.
 * Without idempotency control, a retry on POST /comments would create a duplicate comment.
 * With this interceptor, the second attempt with the same key is rejected (409 Conflict).
 *
 * Flow:
 *   1. preHandle: check if key was already processed → throw IdempotencyConflictException.
 *   2. afterCompletion: if response was 2xx → mark the key as processed (24h TTL via cache).
 *
 * Storing in afterCompletion (not preHandle) ensures that a FAILED first attempt
 * (e.g. 500 error) does NOT block a legitimate retry.
 *
 * Limitation: if the key TTL expires, a duplicate can slip through. For production,
 * increase the TTL or use a persistent store (Redis). Documented trade-off.
 */
public class IdempotencyInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyInterceptor.class);
    static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final Cache idempotencyCache;

    public IdempotencyInterceptor(Cache idempotencyCache) {
        this.idempotencyCache = idempotencyCache;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String key = request.getHeader(IDEMPOTENCY_KEY_HEADER);
        if (key == null || key.isBlank()) {
            return true;
        }

        if (idempotencyCache.get(key) != null) {
            throw new IdempotencyConflictException(key);
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return;
        }

        String key = request.getHeader(IDEMPOTENCY_KEY_HEADER);
        if (key == null || key.isBlank()) {
            return;
        }

        int status = response.getStatus();
        if (status >= 200 && status < 300) {
            idempotencyCache.put(key, Boolean.TRUE);
            log.debug("Idempotency-Key '{}' recorded after successful response {}", key, status);
        }
    }
}
