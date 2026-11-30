package com.friendlyeshop.payment.messaging.outbox.repository;

import com.friendlyeshop.payment.messaging.outbox.model.OutboxMessage;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, UUID> {
}
