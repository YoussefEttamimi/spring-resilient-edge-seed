package com.community.aggregator.infrastructure.config;

import com.community.aggregator.infrastructure.web.IdempotencyInterceptor;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Objects;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final CacheManager cacheManager;

    public WebMvcConfig(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(idempotencyInterceptor())
                .addPathPatterns("/api/v1/**");
    }

    private IdempotencyInterceptor idempotencyInterceptor() {
        return new IdempotencyInterceptor(
                Objects.requireNonNull(cacheManager.getCache("idempotency-keys"),
                        "idempotency-keys cache must be configured")
        );
    }
}
