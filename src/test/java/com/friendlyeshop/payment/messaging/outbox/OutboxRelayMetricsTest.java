package com.friendlyeshop.payment.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.messaging.outbox.repository.OutboxDeliveryRepository;
import com.friendlyeshop.payment.model.enums.OutboxBroker;
import com.friendlyeshop.payment.model.enums.OutboxStatus;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class OutboxRelayMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private final OutboxDeliveryRepository deliveryRepository =
            mock(OutboxDeliveryRepository.class);

    @Test
    void exposesPendingGaugesAndPublishCounters() {
        when(deliveryRepository.countByIdBrokerAndStatus(OutboxBroker.KAFKA, OutboxStatus.PENDING))
                .thenReturn(3L);
        OutboxRelayMetrics metrics = new OutboxRelayMetrics(registry, deliveryRepository);

        metrics.published(OutboxBroker.KAFKA);
        metrics.publishFailed(OutboxBroker.KAFKA);

        assertThat(registry.get("outbox_pending_count").tag("broker", "KAFKA").gauge().value())
                .isEqualTo(3.0);
        assertThat(registry.get("outbox_pending_count").tag("broker", "RABBIT").gauge().value())
                .isZero();
        assertThat(registry.get("outbox_published_total").tag("broker", "KAFKA").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("outbox_publish_failures_total").tag("broker", "KAFKA").counter().count())
                .isEqualTo(1.0);
    }
}
