package com.friendlyeshop.payment.messaging.rabbit.model.dto;

import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentCommandMessage(
        UUID attemptId,
        String provider,
        String idempotencyKey,
        UUID orderId,
        UUID tenantId,
        BigDecimal amount,
        String currency,
        PaymentOutcome outcome,
        String providerReference,
        Instant requestedAt) {
}
