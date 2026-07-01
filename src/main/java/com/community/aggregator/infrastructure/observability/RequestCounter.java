package com.community.aggregator.infrastructure.observability;

import com.community.aggregator.domain.port.out.ObservabilityPort;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demonstrates the Java Memory Model (JMM) in practice.
 *
 * AtomicInteger — thread-safe counter without synchronization overhead.
 *   Uses CAS (Compare-And-Swap) CPU instructions, avoiding lock contention.
 *   Safe to increment from multiple threads concurrently (Servlet threads).
 *
 * volatile boolean — guarantees visibility across threads without atomicity.
 *   The JMM allows each thread to cache variables in CPU registers/L1 cache.
 *   Without "volatile", thread A writing degradedMode=true might not be visible
 *   to thread B for an indeterminate time. "volatile" forces a memory barrier:
 *   the write goes directly to main memory and all subsequent reads see it.
 *   Use volatile for single-writer/multi-reader flags; use AtomicBoolean when
 *   you need compare-and-set semantics.
 *
 * Both are exposed as Micrometer Gauges, visible at GET /actuator/metrics:
 *   - aggregator.requests.successful
 *   - aggregator.degraded.mode (1 = degraded, 0 = healthy)
 *
 * To detect memory leaks via Actuator:
 *   Watch GET /actuator/metrics/jvm.memory.used?tag=area:heap
 *   A healthy app's heap stays within bounds (saw-tooth GC pattern).
 *   A leak shows monotonic growth that never returns to baseline.
 */
@Component
public class RequestCounter implements ObservabilityPort {

    private final AtomicInteger successCount = new AtomicInteger(0);
    private volatile boolean degradedMode = false;

    public RequestCounter(MeterRegistry registry) {
        Gauge.builder("aggregator.requests.successful", successCount, AtomicInteger::get)
                .description("Total successful requests processed by this instance")
                .register(registry);

        Gauge.builder("aggregator.degraded.mode", this, c -> c.degradedMode ? 1.0 : 0.0)
                .description("1 if the external API circuit breaker is open (degraded mode), 0 otherwise")
                .register(registry);
    }

    public void recordSuccess() {
        successCount.incrementAndGet();
    }

    public void enterDegradedMode() {
        this.degradedMode = true;
    }

    public void exitDegradedMode() {
        this.degradedMode = false;
    }

    public int getSuccessCount() {
        return successCount.get();
    }

    public boolean isDegradedMode() {
        return degradedMode;
    }
}
