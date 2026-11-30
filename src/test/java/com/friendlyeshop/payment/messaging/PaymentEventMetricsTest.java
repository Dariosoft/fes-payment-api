package com.friendlyeshop.payment.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.model.enums.PaymentOutboxStatus;
import com.friendlyeshop.payment.repository.PaymentOutboxRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class PaymentEventMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private final PaymentOutboxRepository outboxRepository = mock(PaymentOutboxRepository.class);

    @Test
    void exposesCountersAndPendingGauge() {
        when(outboxRepository.countByStatus(PaymentOutboxStatus.PENDING)).thenReturn(2L);
        PaymentEventMetrics metrics = new PaymentEventMetrics(registry, outboxRepository);

        metrics.processed();
        metrics.duplicate();
        metrics.queued();
        metrics.publishFailed();

        assertThat(counter("payments_processed_total")).isEqualTo(1.0);
        assertThat(counter("payments_duplicate_commands_total")).isEqualTo(1.0);
        assertThat(counter("payments_events_queued_total")).isEqualTo(1.0);
        assertThat(counter("payments_kafka_publish_failures_total")).isEqualTo(1.0);
        assertThat(registry.get("payments_outbox_pending_count").gauge().value()).isEqualTo(2.0);
    }

    private double counter(String name) {
        return registry.get(name).counter().count();
    }
}
