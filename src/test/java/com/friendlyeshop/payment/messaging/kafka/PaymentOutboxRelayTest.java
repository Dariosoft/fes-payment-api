package com.friendlyeshop.payment.messaging.kafka;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.messaging.PaymentEventMetrics;
import com.friendlyeshop.payment.messaging.kafka.publisher.KafkaPaymentEventPublisher;
import com.friendlyeshop.payment.model.PaymentOutbox;
import com.friendlyeshop.payment.model.enums.PaymentOutboxStatus;
import com.friendlyeshop.payment.repository.PaymentOutboxRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class PaymentOutboxRelayTest {

    @Mock
    private PaymentOutboxRepository outboxRepository;

    @Mock
    private KafkaPaymentEventPublisher publisher;

    @Mock
    private PaymentEventMetrics metrics;

    @Mock
    private PaymentOutbox event;

    private PaymentOutboxRelay relay;

    private UUID eventId;

    private UUID orderId;

    @BeforeEach
    void setUp() {
        relay = new PaymentOutboxRelay(outboxRepository, publisher, metrics, 50);
        eventId = UUID.randomUUID();
        orderId = UUID.randomUUID();
    }

    @Test
    void marksPublishedWhenKafkaConfirms() {
        stubEvent();
        when(publisher.publish(orderId, "{}")).thenReturn(true);
        when(outboxRepository.findReadyToPublish(
                eq(PaymentOutboxStatus.PENDING), any(Instant.class), any(Pageable.class)))
                .thenReturn(List.of(event));
        when(outboxRepository.markPublished(
                eq(eventId), eq(PaymentOutboxStatus.PUBLISHED), any(Instant.class)))
                .thenReturn(1);

        relay.publishPending();

        verify(outboxRepository).markPublished(
                eq(eventId), eq(PaymentOutboxStatus.PUBLISHED), any(Instant.class));
    }

    @Test
    void recordsFailureWhenKafkaDoesNotConfirm() {
        stubEvent();
        when(publisher.publish(orderId, "{}")).thenReturn(false);
        when(outboxRepository.findReadyToPublish(
                eq(PaymentOutboxStatus.PENDING), any(Instant.class), any(Pageable.class)))
                .thenReturn(List.of(event));

        relay.publishPending();

        verify(outboxRepository).recordFailure(eq(eventId), any(Instant.class));
        verify(metrics).publishFailed();
    }

    private void stubEvent() {
        when(event.getEventId()).thenReturn(eventId);
        when(event.getOrderId()).thenReturn(orderId);
        when(event.getPayload()).thenReturn("{}");
        lenient().when(event.getAttempts()).thenReturn(0);
    }
}
