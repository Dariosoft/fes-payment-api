package com.friendlyeshop.payment.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class PaymentOutboxBackoffTest {

    @Test
    void growsExponentiallyUpToTheCeiling() {
        assertThat(PaymentOutboxBackoff.delayFor(0)).isEqualTo(Duration.ofSeconds(1));
        assertThat(PaymentOutboxBackoff.delayFor(1)).isEqualTo(Duration.ofSeconds(1));
        assertThat(PaymentOutboxBackoff.delayFor(3)).isEqualTo(Duration.ofSeconds(4));
        assertThat(PaymentOutboxBackoff.delayFor(100)).isEqualTo(Duration.ofMinutes(5));
    }
}
