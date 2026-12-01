package com.friendlyeshop.payment.messaging.kafka.codec;

import static org.assertj.core.api.Assertions.assertThat;

import com.friendlyeshop.payment.messaging.kafka.model.dto.PaymentEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PaymentEventCodecTest {

    private final PaymentEventCodec codec =
            new PaymentEventCodec(JsonMapper.builder().build());

    @Test
    void encodesThePaymentEvent() {
        UUID orderId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();
        PaymentEvent event = new PaymentEvent(
                attemptId,
                PaymentEvent.APPROVED,
                Instant.parse("2026-11-30T12:00:00Z"),
                orderId,
                UUID.randomUUID(),
                attemptId,
                "simulated",
                "ref",
                new BigDecimal("10.00"),
                "ARS",
                null);

        assertThat(codec.encode(event))
                .contains("\"eventType\":\"payment.approved\"")
                .contains(orderId.toString())
                .contains(attemptId.toString());
    }
}
