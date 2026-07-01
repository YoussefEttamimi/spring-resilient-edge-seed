package com.community.aggregator;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test: verifies the entire Spring application context loads without errors.
 * This catches missing beans, circular dependencies, and misconfigured properties.
 */
@SpringBootTest
@ActiveProfiles("test")
class AggregatorApplicationTest {

    @Test
    void contextLoads() {
        // If the context fails to load, Spring throws an exception before this line.
    }
}
