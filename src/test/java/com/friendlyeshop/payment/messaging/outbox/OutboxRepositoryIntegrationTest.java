package com.friendlyeshop.payment.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import com.friendlyeshop.payment.messaging.outbox.model.OutboxDelivery;
import com.friendlyeshop.payment.messaging.outbox.model.OutboxMessage;
import com.friendlyeshop.payment.messaging.outbox.model.dto.PendingDelivery;
import com.friendlyeshop.payment.messaging.outbox.repository.OutboxDeliveryRepository;
import com.friendlyeshop.payment.messaging.outbox.repository.OutboxMessageRepository;
import com.friendlyeshop.payment.model.enums.OutboxBroker;
import com.friendlyeshop.payment.model.enums.OutboxStatus;
import com.friendlyeshop.payment.repository.PaymentAttemptRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers
class OutboxRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private OutboxMessageRepository messageRepository;

    @Autowired
    private OutboxDeliveryRepository deliveryRepository;

    @Autowired
    private PaymentAttemptRepository attemptRepository;

    @Test
    void storesMessagesAndFindsPendingKafkaDeliveries() {
        UUID messageId = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();
        Instant now = Instant.now();
        messageRepository.saveAndFlush(OutboxMessage.create(
                messageId, "payment.approved", aggregateId, "{\"a\": 1}", now));
        deliveryRepository.save(OutboxDelivery.pending(messageId, OutboxBroker.KAFKA, now));

        List<PendingDelivery> pending = deliveryRepository.findReady(
                OutboxBroker.KAFKA,
                OutboxStatus.PENDING,
                now.plusSeconds(1),
                PageRequest.of(0, 10));
        assertThat(pending).hasSize(1);
        assertThat(pending.getFirst().messageId()).isEqualTo(messageId);
        assertThat(pending.getFirst().eventType()).isEqualTo("payment.approved");
        assertThat(pending.getFirst().payload()).isEqualTo("{\"a\": 1}");

        assertThat(deliveryRepository.markPublished(
                messageId, OutboxBroker.KAFKA, OutboxStatus.PUBLISHED, now))
                .isEqualTo(1);
        assertThat(deliveryRepository.countByIdBrokerAndStatus(
                OutboxBroker.KAFKA, OutboxStatus.PENDING))
                .isZero();
    }

    @Test
    void insertsPaymentAttemptsIdempotently() {
        UUID orderId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        Instant now = Instant.now();

        int first = attemptRepository.insertIfAbsent(
                UUID.randomUUID(),
                orderId,
                tenantId,
                "simulated",
                "PENDING",
                "idem-1",
                new BigDecimal("10.00"),
                "ARS",
                now,
                now);
        int second = attemptRepository.insertIfAbsent(
                UUID.randomUUID(),
                orderId,
                tenantId,
                "simulated",
                "PENDING",
                "idem-1",
                new BigDecimal("10.00"),
                "ARS",
                now,
                now);

        assertThat(first).isEqualTo(1);
        assertThat(second).isZero();
        assertThat(attemptRepository.findByIdempotencyKey("idem-1"))
                .get()
                .satisfies(attempt -> {
                    assertThat(attempt.getOrderId()).isEqualTo(orderId);
                    assertThat(attempt.getTenantId()).isEqualTo(tenantId);
                    assertThat(attempt.getAmount()).isEqualByComparingTo("10.00");
                });
    }
}
