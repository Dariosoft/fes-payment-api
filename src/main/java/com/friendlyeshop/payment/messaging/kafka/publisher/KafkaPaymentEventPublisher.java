package com.friendlyeshop.payment.messaging.kafka.publisher;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaPaymentEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;

    private final String topic;

    private final long sendTimeoutMs;

    public KafkaPaymentEventPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${app.payments.kafka-topic:payments.events}") String topic,
            @Value("${app.payments.kafka-send-timeout-ms:5000}") long sendTimeoutMs) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.sendTimeoutMs = sendTimeoutMs;
    }

    public boolean publish(UUID orderId, String payload) {
        try {
            kafkaTemplate.send(topic, orderId.toString(), payload)
                    .get(sendTimeoutMs, TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException | RuntimeException exception) {
            return false;
        }
    }
}
