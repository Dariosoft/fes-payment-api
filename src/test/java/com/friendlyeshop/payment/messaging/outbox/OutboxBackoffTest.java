package com.friendlyeshop.payment.messaging.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class OutboxBackoffTest {

    @Test
    void growsExponentiallyUpToTheCeiling() {
        assertThat(OutboxBackoff.delayFor(0)).isEqualTo(Duration.ofSeconds(1));
        assertThat(OutboxBackoff.delayFor(1)).isEqualTo(Duration.ofSeconds(1));
        assertThat(OutboxBackoff.delayFor(3)).isEqualTo(Duration.ofSeconds(4));
        assertThat(OutboxBackoff.delayFor(100)).isEqualTo(Duration.ofMinutes(5));
    }
}
