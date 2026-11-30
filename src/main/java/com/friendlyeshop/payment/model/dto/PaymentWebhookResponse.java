package com.friendlyeshop.payment.model.dto;

import java.util.UUID;

public record PaymentWebhookResponse(UUID attemptId, String status) {
}
