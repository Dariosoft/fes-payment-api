package com.friendlyeshop.payment.model.dto;

import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record PaymentWebhookRequest(
        @NotBlank @Size(max = 200) String idempotencyKey,
        @NotNull UUID orderId,
        @NotNull UUID tenantId,
        @NotNull @DecimalMin("0.00") BigDecimal amount,
        @NotBlank @Pattern(regexp = "ARS|USD") String currency,
        @NotNull PaymentOutcome outcome,
        @Size(max = 200) String providerReference) {
}
