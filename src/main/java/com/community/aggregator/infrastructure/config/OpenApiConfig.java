package com.community.aggregator.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Resilient Public Data Aggregator API")
                        .description("""
                                Community seed project demonstrating Hexagonal Architecture,
                                anti-N+1 JPA patterns, Resilience4j Circuit Breaker, and
                                idempotency-key handling in a Spring Boot 3 / Java 21 application.
                                """)
                        .version("0.0.1-SNAPSHOT")
                        .contact(new Contact().name("Community Seed").url("https://github.com"))
                        .license(new License().name("MIT")));
    }
}
