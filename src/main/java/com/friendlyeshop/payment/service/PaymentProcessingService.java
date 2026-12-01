package com.friendlyeshop.payment.service;

import com.friendlyeshop.payment.client.PaymentDecision;
import com.friendlyeshop.payment.client.PaymentProvider;
import com.friendlyeshop.payment.exception.InvalidPaymentCommandException;
import com.friendlyeshop.payment.messaging.PaymentEventMetrics;
import com.friendlyeshop.payment.messaging.kafka.codec.PaymentEventCodec;
import com.friendlyeshop.payment.messaging.kafka.model.dto.PaymentEvent;
import com.friendlyeshop.payment.messaging.outbox.model.OutboxDelivery;
import com.friendlyeshop.payment.messaging.outbox.model.OutboxDeliveryId;
import com.friendlyeshop.payment.messaging.outbox.model.OutboxMessage;
import com.friendlyeshop.payment.messaging.outbox.repository.OutboxDeliveryRepository;
import com.friendlyeshop.payment.messaging.outbox.repository.OutboxMessageRepository;
import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.model.PaymentAttempt;
import com.friendlyeshop.payment.model.enums.OutboxBroker;
import com.friendlyeshop.payment.repository.PaymentAttemptRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentProcessingService {

    private final PaymentAttemptRepository attemptRepository;

    private final OutboxMessageRepository outboxMessageRepository;

    private final OutboxDeliveryRepository outboxDeliveryRepository;

    private final PaymentProvider provider;

    private final PaymentEventCodec eventCodec;

    private final PaymentEventMetrics metrics;

    public PaymentProcessingService(
            PaymentAttemptRepository attemptRepository,
            OutboxMessageRepository outboxMessageRepository,
            OutboxDeliveryRepository outboxDeliveryRepository,
            PaymentProvider provider,
            PaymentEventCodec eventCodec,
            PaymentEventMetrics metrics) {
        this.attemptRepository = attemptRepository;
        this.outboxMessageRepository = outboxMessageRepository;
        this.outboxDeliveryRepository = outboxDeliveryRepository;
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
        PaymentEvent event = PaymentEvent.from(attempt);
        OutboxDeliveryId deliveryId =
                new OutboxDeliveryId(event.eventId(), OutboxBroker.KAFKA);
        if (outboxDeliveryRepository.existsById(deliveryId)) {
            return;
        }
        if (!outboxMessageRepository.existsById(event.eventId())) {
            outboxMessageRepository.saveAndFlush(OutboxMessage.create(
                    event.eventId(),
                    event.eventType(),
                    event.orderId(),
                    eventCodec.encode(event),
                    event.occurredAt()));
        }
        outboxDeliveryRepository.save(OutboxDelivery.pending(
                event.eventId(), OutboxBroker.KAFKA, event.occurredAt()));
        metrics.queued();
    }
}
