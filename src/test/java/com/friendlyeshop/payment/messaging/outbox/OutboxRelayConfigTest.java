package com.friendlyeshop.payment.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.friendlyeshop.payment.messaging.kafka.publisher.KafkaOutboxPublisher;
import com.friendlyeshop.payment.messaging.outbox.repository.OutboxDeliveryRepository;
import org.junit.jupiter.api.Test;

class OutboxRelayConfigTest {

    @Test
    void createsTheKafkaRelay() {
        OutboxRelay relay = new OutboxRelayConfig().kafkaOutboxRelay(
                mock(OutboxDeliveryRepository.class),
                mock(KafkaOutboxPublisher.class),
                mock(OutboxRelayMetrics.class),
                50);

        assertThat(relay).isNotNull();
    }
}
