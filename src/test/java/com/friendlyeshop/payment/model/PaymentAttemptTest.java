package com.friendlyeshop.payment.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.friendlyeshop.payment.model.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PaymentAttemptTest {

    private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");

    @Test
    void approvesAndRejectsAnAttempt() {
        PaymentAttempt attempt = attempt();

        assertThat(attempt.isPending()).isTrue();
        attempt.approve("ref", NOW);
        assertThat(attempt.isPending()).isFalse();
        assertThat(attempt.getStatus()).isEqualTo(PaymentStatus.APPROVED);
        assertThat(attempt.getProviderReference()).isEqualTo("ref");
        assertThat(attempt.getUpdatedAt()).isEqualTo(NOW);

        attempt.reject("DECLINED", NOW.plusSeconds(1));
        assertThat(attempt.getStatus()).isEqualTo(PaymentStatus.REJECTED);
        assertThat(attempt.getReason()).isEqualTo("DECLINED");
    }

    @Test
    void exposesItsFields() {
        PaymentAttempt attempt = attempt();

        assertThat(attempt.getId()).isEqualTo(id(attempt));
        assertThat(attempt.getOrderId()).isNotNull();
        assertThat(attempt.getTenantId()).isNotNull();
        assertThat(attempt.getProvider()).isEqualTo("simulated");
        assertThat(attempt.getIdempotencyKey()).isEqualTo("idem-1");
        assertThat(attempt.getAmount()).isEqualByComparingTo("10.00");
        assertThat(attempt.getCurrency()).isEqualTo("ARS");
    }

    @Test
    void stampsTimestampsOnLifecycleCallbacks() {
        PaymentAttempt attempt = new PaymentAttempt();

        attempt.onCreate();
        assertThat(attempt.getCreatedAt()).isNotNull();
        assertThat(attempt.getUpdatedAt()).isNotNull();

        attempt.onUpdate();
        assertThat(attempt.getUpdatedAt()).isNotNull();
    }

    private PaymentAttempt attempt() {
        PaymentAttempt attempt = new PaymentAttempt();
        ReflectionTestUtils.setField(attempt, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(attempt, "orderId", UUID.randomUUID());
        ReflectionTestUtils.setField(attempt, "tenantId", UUID.randomUUID());
        ReflectionTestUtils.setField(attempt, "provider", "simulated");
        ReflectionTestUtils.setField(attempt, "status", PaymentStatus.PENDING);
        ReflectionTestUtils.setField(attempt, "idempotencyKey", "idem-1");
        ReflectionTestUtils.setField(attempt, "amount", new BigDecimal("10.00"));
        ReflectionTestUtils.setField(attempt, "currency", "ARS");
        return attempt;
    }

    private UUID id(PaymentAttempt attempt) {
        return (UUID) ReflectionTestUtils.getField(attempt, "id");
    }
}
