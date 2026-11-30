package com.friendlyeshop.payment.messaging.outbox;

import com.friendlyeshop.payment.messaging.kafka.publisher.KafkaOutboxPublisher;
import com.friendlyeshop.payment.messaging.outbox.repository.OutboxDeliveryRepository;
import com.friendlyeshop.payment.model.enums.OutboxBroker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class OutboxRelayConfig {

    @Bean
    public OutboxRelay kafkaOutboxRelay(
            OutboxDeliveryRepository deliveryRepository,
            KafkaOutboxPublisher publisher,
            OutboxRelayMetrics metrics,
            @Value("${app.outbox.batch-size:50}") int batchSize) {
        return new OutboxRelay(OutboxBroker.KAFKA, deliveryRepository, publisher, metrics, batchSize);
    }
}
