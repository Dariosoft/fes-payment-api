package com.friendlyeshop.payment.messaging.kafka.publisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class KafkaPaymentEventPublisherTest {

    private static final String TOPIC = "payments.events";

    private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);

    @Test
    void reportsSuccessWhenKafkaConfirms() {
        UUID orderId = UUID.randomUUID();
        KafkaPaymentEventPublisher publisher = publisher(1000);
        when(kafkaTemplate.send(TOPIC, orderId.toString(), "{}"))
                .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

        assertThat(publisher.publish(orderId, "{}")).isTrue();
    }

    @Test
    void reportsFailureWhenKafkaCompletesExceptionally() {
        UUID orderId = UUID.randomUUID();
        KafkaPaymentEventPublisher publisher = publisher(1000);
        CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("broker down"));
        when(kafkaTemplate.send(TOPIC, orderId.toString(), "{}")).thenReturn(failed);

        assertThat(publisher.publish(orderId, "{}")).isFalse();
    }

    @Test
    void reportsFailureWhenTimeoutExpires() {
        UUID orderId = UUID.randomUUID();
        KafkaPaymentEventPublisher publisher = publisher(5);
        when(kafkaTemplate.send(TOPIC, orderId.toString(), "{}"))
                .thenReturn(new CompletableFuture<>());

        assertThat(publisher.publish(orderId, "{}")).isFalse();
    }

    @Test
    void reportsFailureWhenKafkaTemplateThrows() {
        UUID orderId = UUID.randomUUID();
        KafkaPaymentEventPublisher publisher = publisher(1000);
        when(kafkaTemplate.send(TOPIC, orderId.toString(), "{}"))
                .thenThrow(new IllegalStateException("unavailable"));

        assertThat(publisher.publish(orderId, "{}")).isFalse();
    }

    @Test
    void reportsFailureWhenInterrupted() throws Exception {
        UUID orderId = UUID.randomUUID();
        KafkaPaymentEventPublisher publisher = publisher(1000);
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, String>> future = mock(CompletableFuture.class);
        when(future.get(anyLong(), any())).thenThrow(new InterruptedException("stop"));
        when(kafkaTemplate.send(TOPIC, orderId.toString(), "{}")).thenReturn(future);

        assertThat(publisher.publish(orderId, "{}")).isFalse();
        assertThat(Thread.interrupted()).isTrue();
    }

    private KafkaPaymentEventPublisher publisher(long sendTimeoutMs) {
        return new KafkaPaymentEventPublisher(kafkaTemplate, TOPIC, sendTimeoutMs);
    }
}
