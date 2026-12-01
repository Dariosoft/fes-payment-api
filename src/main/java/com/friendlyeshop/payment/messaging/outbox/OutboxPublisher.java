package com.friendlyeshop.payment.messaging.outbox;

import com.friendlyeshop.payment.messaging.outbox.model.dto.PendingDelivery;

public interface OutboxPublisher {

    OutboxPublishOutcome publish(PendingDelivery delivery);
}
