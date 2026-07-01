package com.community.aggregator.infrastructure.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Configures Caffeine caches for the dev/test profiles.
 * In the docker profile, Spring Boot auto-configures Redis via spring.cache.type=redis.
 *
 * "idempotency-keys" cache is used by IdempotencyInterceptor and has a longer TTL
 * than the data caches (24 h vs 5 min), since processed request keys must survive
 * across multiple API calls within a client retry window.
 */
@Configuration
@Profile("!docker")
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCache institutionsList = buildCache("institutions-list", 5, TimeUnit.MINUTES, 1_000);
        CaffeineCache idempotencyKeys = buildCache("idempotency-keys", 24, TimeUnit.HOURS, 100_000);

        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(institutionsList, idempotencyKeys));
        return manager;
    }

    private CaffeineCache buildCache(String name, long duration, TimeUnit unit, long maxSize) {
        return new CaffeineCache(name,
                Caffeine.newBuilder()
                        .expireAfterWrite(duration, unit)
                        .maximumSize(maxSize)
                        .recordStats()
                        .build());
    }
}
