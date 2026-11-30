package com.friendlyeshop.payment.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class PaymentEventMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    @Test
    void exposesProcessingCounters() {
        PaymentEventMetrics metrics = new PaymentEventMetrics(registry);

        metrics.processed();
        metrics.duplicate();
        metrics.queued();

        assertThat(counter("payments_processed_total")).isEqualTo(1.0);
        assertThat(counter("payments_duplicate_commands_total")).isEqualTo(1.0);
        assertThat(counter("payments_events_queued_total")).isEqualTo(1.0);
    }

    private double counter(String name) {
        return registry.get(name).counter().count();
    }
}
