package com.friendlyeshop.payment.messaging.outbox.model;

import com.friendlyeshop.payment.model.enums.OutboxBroker;
import java.util.UUID;

public record PendingDelivery(
        UUID messageId,
        String eventType,
        UUID aggregateId,
        String payload,
        OutboxBroker broker,
        int attempts) {
}
