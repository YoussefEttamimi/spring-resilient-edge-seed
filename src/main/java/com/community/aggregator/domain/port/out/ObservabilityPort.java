package com.community.aggregator.domain.port.out;

/**
 * Output port: allows application services to record business events
 * without importing infrastructure (Micrometer, counters, etc.).
 */
public interface ObservabilityPort {

    void recordSuccess();

    void enterDegradedMode();

    void exitDegradedMode();
}
