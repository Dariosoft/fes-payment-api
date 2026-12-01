package com.friendlyeshop.payment.service;

import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.messaging.rabbit.publisher.PaymentCommandPublisher;
import com.friendlyeshop.payment.model.PaymentAttempt;
import com.friendlyeshop.payment.model.dto.PaymentWebhookRequest;
import com.friendlyeshop.payment.model.dto.PaymentWebhookResponse;
import com.friendlyeshop.payment.model.enums.PaymentStatus;
import com.friendlyeshop.payment.repository.PaymentAttemptRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class PaymentWebhookService {

    private final PaymentAttemptRepository attemptRepository;

    private final PaymentCommandPublisher commandPublisher;

    public PaymentWebhookService(
            PaymentAttemptRepository attemptRepository,
            PaymentCommandPublisher commandPublisher) {
        this.attemptRepository = attemptRepository;
        this.commandPublisher = commandPublisher;
    }

    public PaymentWebhookResponse accept(String provider, PaymentWebhookRequest request) {
        Instant now = Instant.now();
        attemptRepository.insertIfAbsent(
                UUID.randomUUID(),
                request.orderId(),
                request.tenantId(),
                provider,
                PaymentStatus.PENDING.name(),
                request.idempotencyKey(),
                request.amount(),
                request.currency(),
                now,
                now);
        PaymentAttempt attempt = attemptRepository.findByIdempotencyKey(request.idempotencyKey())
                .orElseThrow(() -> new IllegalStateException(
                        "Payment attempt was not persisted for idempotency key"));
        if (attempt.isPending()) {
            commandPublisher.publish(commandFor(attempt, provider, request, now));
        }
        return new PaymentWebhookResponse(attempt.getId(), attempt.getStatus().name());
    }

    private PaymentCommandMessage commandFor(
            PaymentAttempt attempt, String provider, PaymentWebhookRequest request, Instant requestedAt) {
        return new PaymentCommandMessage(
                attempt.getId(),
                provider,
                attempt.getIdempotencyKey(),
                attempt.getOrderId(),
                attempt.getTenantId(),
                attempt.getAmount(),
                attempt.getCurrency(),
                request.outcome(),
                request.providerReference(),
                requestedAt);
    }
}
