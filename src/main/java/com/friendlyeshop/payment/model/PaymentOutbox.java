package com.friendlyeshop.payment.model;

import com.friendlyeshop.payment.model.enums.PaymentOutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "payment_outbox")
@Getter
public class PaymentOutbox {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentOutboxStatus status;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PaymentOutbox() {
    }

    public static PaymentOutbox pending(
            UUID eventId, UUID orderId, String eventType, String payload, Instant occurredAt) {
        PaymentOutbox outbox = new PaymentOutbox();
        outbox.eventId = eventId;
        outbox.orderId = orderId;
        outbox.eventType = eventType;
        outbox.payload = payload;
        outbox.status = PaymentOutboxStatus.PENDING;
        outbox.attempts = 0;
        outbox.nextAttemptAt = occurredAt;
        outbox.occurredAt = occurredAt;
        outbox.createdAt = occurredAt;
        return outbox;
    }
}
