package com.friendlyeshop.payment.messaging.kafka;

import com.friendlyeshop.payment.messaging.PaymentEventMetrics;
import com.friendlyeshop.payment.messaging.kafka.publisher.KafkaPaymentEventPublisher;
import com.friendlyeshop.payment.messaging.outbox.PaymentOutboxBackoff;
import com.friendlyeshop.payment.model.PaymentOutbox;
import com.friendlyeshop.payment.model.enums.PaymentOutboxStatus;
import com.friendlyeshop.payment.repository.PaymentOutboxRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PaymentOutboxRelay {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentOutboxRelay.class);

    private final PaymentOutboxRepository outboxRepository;

    private final KafkaPaymentEventPublisher publisher;

    private final PaymentEventMetrics metrics;

    private final int batchSize;

    public PaymentOutboxRelay(
            PaymentOutboxRepository outboxRepository,
            KafkaPaymentEventPublisher publisher,
            PaymentEventMetrics metrics,
            @Value("${app.payments.kafka-batch-size:50}") int batchSize) {
        this.outboxRepository = outboxRepository;
        this.publisher = publisher;
        this.metrics = metrics;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${app.payments.kafka-poll-interval-ms:5000}")
    public void publishPending() {
        List<PaymentOutbox> events = outboxRepository.findReadyToPublish(
                PaymentOutboxStatus.PENDING, Instant.now(), PageRequest.of(0, batchSize));
        events.forEach(this::publish);
    }

    private void publish(PaymentOutbox event) {
        if (publisher.publish(event.getOrderId(), event.getPayload())) {
            int updated = outboxRepository.markPublished(
                    event.getEventId(), PaymentOutboxStatus.PUBLISHED, Instant.now());
            if (updated > 0) {
                LOG.info(
                        "Published payment event eventId={} orderId={}",
                        event.getEventId(), event.getOrderId());
            }
            return;
        }
        recordFailure(event);
    }

    private void recordFailure(PaymentOutbox event) {
        int attempts = event.getAttempts() + 1;
        Instant nextAttemptAt = Instant.now().plus(PaymentOutboxBackoff.delayFor(attempts));
        outboxRepository.recordFailure(event.getEventId(), nextAttemptAt);
        metrics.publishFailed();
        LOG.warn(
                "Could not publish payment event eventId={} orderId={} attempts={}",
                event.getEventId(), event.getOrderId(), attempts);
    }
}
