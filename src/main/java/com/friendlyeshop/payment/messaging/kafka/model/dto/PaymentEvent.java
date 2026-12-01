package com.friendlyeshop.payment.messaging.kafka.model.dto;

import com.friendlyeshop.payment.model.PaymentAttempt;
import com.friendlyeshop.payment.model.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentEvent(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        UUID orderId,
        UUID tenantId,
        UUID attemptId,
        String provider,
        String providerReference,
        BigDecimal amount,
        String currency,
        String reason) {

    public static final String APPROVED = "payment.approved";

    public static final String REJECTED = "payment.rejected";

    public static PaymentEvent from(PaymentAttempt attempt) {
        String eventType = attempt.getStatus() == PaymentStatus.APPROVED ? APPROVED : REJECTED;
        return new PaymentEvent(
                attempt.getId(),
                eventType,
                attempt.getUpdatedAt(),
                attempt.getOrderId(),
                attempt.getTenantId(),
                attempt.getId(),
                attempt.getProvider(),
                attempt.getProviderReference(),
                attempt.getAmount(),
                attempt.getCurrency(),
                attempt.getReason());
    }
}
