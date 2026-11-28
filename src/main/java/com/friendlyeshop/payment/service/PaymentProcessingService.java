package com.friendlyeshop.payment.service;

import com.friendlyeshop.payment.client.PaymentDecision;
import com.friendlyeshop.payment.client.PaymentProvider;
import com.friendlyeshop.payment.exception.InvalidPaymentCommandException;
import com.friendlyeshop.payment.messaging.PaymentEventMetrics;
import com.friendlyeshop.payment.messaging.kafka.codec.PaymentEventCodec;
import com.friendlyeshop.payment.messaging.kafka.model.PaymentEvent;
import com.friendlyeshop.payment.messaging.rabbit.model.PaymentCommandMessage;
import com.friendlyeshop.payment.model.PaymentAttempt;
import com.friendlyeshop.payment.model.PaymentOutbox;
import com.friendlyeshop.payment.repository.PaymentAttemptRepository;
import com.friendlyeshop.payment.repository.PaymentOutboxRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentProcessingService {

    private final PaymentAttemptRepository attemptRepository;

    private final PaymentOutboxRepository outboxRepository;

    private final PaymentProvider provider;

    private final PaymentEventCodec eventCodec;

    private final PaymentEventMetrics metrics;

    public PaymentProcessingService(
            PaymentAttemptRepository attemptRepository,
            PaymentOutboxRepository outboxRepository,
            PaymentProvider provider,
            PaymentEventCodec eventCodec,
            PaymentEventMetrics metrics) {
        this.attemptRepository = attemptRepository;
        this.outboxRepository = outboxRepository;
        this.provider = provider;
        this.eventCodec = eventCodec;
        this.metrics = metrics;
    }

    @Transactional
    public void processCommand(PaymentCommandMessage command) {
        PaymentAttempt attempt = attemptRepository.findByIdForUpdate(command.attemptId())
                .orElseThrow(() -> new InvalidPaymentCommandException(
                        "Unknown payment attempt " + command.attemptId()));
        if (!attempt.isPending()) {
            ensureOutbox(attempt);
            metrics.duplicate();
            return;
        }
        PaymentDecision decision = provider.authorize(command);
        Instant now = Instant.now();
        if (decision.approved()) {
            attempt.approve(decision.providerReference(), now);
        } else {
            attempt.reject(decision.reason(), now);
        }
        attemptRepository.save(attempt);
        ensureOutbox(attempt);
        metrics.processed();
    }

    private void ensureOutbox(PaymentAttempt attempt) {
        if (outboxRepository.existsById(attempt.getId())) {
            return;
        }
        PaymentEvent event = PaymentEvent.from(attempt);
        PaymentOutbox outbox = PaymentOutbox.pending(
                event.eventId(),
                event.orderId(),
                event.eventType(),
                eventCodec.encode(event),
                event.occurredAt());
        outboxRepository.save(outbox);
        metrics.queued();
    }
}
