package com.friendlyeshop.payment.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SimulatedPaymentProviderTest {

    private final SimulatedPaymentProvider provider = new SimulatedPaymentProvider();

    @Test
    void approvesWhenOutcomeIsApproved() {
        PaymentDecision decision = provider.authorize(command(PaymentOutcome.APPROVED, "ref"));

        assertThat(decision.approved()).isTrue();
        assertThat(decision.providerReference()).isEqualTo("ref");
        assertThat(decision.reason()).isNull();
    }

    @Test
    void generatesReferenceWhenApprovedWithoutOne() {
        PaymentDecision decision = provider.authorize(command(PaymentOutcome.APPROVED, null));

        assertThat(decision.approved()).isTrue();
        assertThat(decision.providerReference()).startsWith("sim-");
    }

    @Test
    void rejectsWhenOutcomeIsRejected() {
        PaymentDecision decision = provider.authorize(command(PaymentOutcome.REJECTED, "ref"));

        assertThat(decision.approved()).isFalse();
        assertThat(decision.reason()).isEqualTo("SIMULATED_REJECTION");
    }

    private PaymentCommandMessage command(PaymentOutcome outcome, String reference) {
        return new PaymentCommandMessage(
                UUID.randomUUID(),
                "simulated",
                "key",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "ARS",
                outcome,
                reference,
                Instant.now());
    }
}
