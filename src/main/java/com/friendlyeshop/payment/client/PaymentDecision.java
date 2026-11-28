package com.friendlyeshop.payment.client;

public record PaymentDecision(boolean approved, String providerReference, String reason) {
}
