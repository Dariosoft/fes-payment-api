package com.friendlyeshop.payment.messaging.rabbit.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.friendlyeshop.payment.exception.InvalidPaymentCommandException;
import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PaymentCommandCodecTest {

    private final PaymentCommandCodec codec =
            new PaymentCommandCodec(JsonMapper.builder().build());

    private final UUID attemptId = UUID.randomUUID();

    private final UUID orderId = UUID.randomUUID();

    private final UUID tenantId = UUID.randomUUID();

    @Test
    void roundTripsACommand() {
        PaymentCommandMessage command = new PaymentCommandMessage(
                attemptId,
                "simulated",
                "idem-1",
                orderId,
                tenantId,
                new BigDecimal("10.00"),
                "ARS",
                PaymentOutcome.APPROVED,
                "ref",
                Instant.parse("2026-11-30T12:00:00Z"));

        PaymentCommandMessage decoded = codec.decode(
                codec.encode(command).getBytes(StandardCharsets.UTF_8));

        assertThat(decoded.attemptId()).isEqualTo(attemptId);
        assertThat(decoded.provider()).isEqualTo("simulated");
        assertThat(decoded.idempotencyKey()).isEqualTo("idem-1");
        assertThat(decoded.orderId()).isEqualTo(orderId);
        assertThat(decoded.tenantId()).isEqualTo(tenantId);
        assertThat(decoded.amount()).isEqualByComparingTo("10.00");
        assertThat(decoded.currency()).isEqualTo("ARS");
        assertThat(decoded.outcome()).isEqualTo(PaymentOutcome.APPROVED);
        assertThat(decoded.providerReference()).isEqualTo("ref");
        assertThat(decoded.requestedAt()).isEqualTo(Instant.parse("2026-11-30T12:00:00Z"));
    }

    @Test
    void treatsMissingProviderReferenceAsNull() {
        PaymentCommandMessage decoded = decode(baseJson());

        assertThat(decoded.providerReference()).isNull();
    }

    @Test
    void treatsBlankProviderReferenceAsNull() {
        String json = baseJson().replace("}", ",\"providerReference\":\"  \"}");

        assertThat(decode(json).providerReference()).isNull();
    }

    @Test
    void rejectsNullBody() {
        assertThatThrownBy(() -> codec.decode(null))
                .isInstanceOf(InvalidPaymentCommandException.class);
    }

    @Test
    void rejectsEmptyBody() {
        assertThatThrownBy(() -> codec.decode(new byte[0]))
                .isInstanceOf(InvalidPaymentCommandException.class);
    }

    @Test
    void rejectsMalformedJson() {
        assertThatThrownBy(() -> decode("not-json"))
                .isInstanceOf(InvalidPaymentCommandException.class);
    }

    @Test
    void rejectsNonObjectJson() {
        assertThatThrownBy(() -> decode("[]"))
                .isInstanceOf(InvalidPaymentCommandException.class);
    }

    @Test
    void rejectsMissingField() {
        String json = baseJson().replace("\"orderId\":\"" + orderId + "\",", "");

        assertThatThrownBy(() -> decode(json))
                .isInstanceOf(InvalidPaymentCommandException.class)
                .hasMessageContaining("orderId");
    }

    @Test
    void rejectsInvalidUuid() {
        String json = baseJson().replace(attemptId.toString(), "bad");

        assertThatThrownBy(() -> decode(json))
                .isInstanceOf(InvalidPaymentCommandException.class)
                .hasMessageContaining("attemptId");
    }

    @Test
    void rejectsInvalidAmount() {
        String json = baseJson().replace("\"amount\":10.00", "\"amount\":\"ten\"");

        assertThatThrownBy(() -> decode(json))
                .isInstanceOf(InvalidPaymentCommandException.class)
                .hasMessageContaining("amount");
    }

    @Test
    void rejectsInvalidInstant() {
        String json = baseJson().replace("2026-11-30T12:00:00Z", "yesterday");

        assertThatThrownBy(() -> decode(json))
                .isInstanceOf(InvalidPaymentCommandException.class)
                .hasMessageContaining("requestedAt");
    }

    @Test
    void rejectsInvalidOutcome() {
        String json = baseJson().replace("\"outcome\":\"APPROVED\"", "\"outcome\":\"MAYBE\"");

        assertThatThrownBy(() -> decode(json))
                .isInstanceOf(InvalidPaymentCommandException.class)
                .hasMessageContaining("outcome");
    }

    private PaymentCommandMessage decode(String json) {
        return codec.decode(json.getBytes(StandardCharsets.UTF_8));
    }

    private String baseJson() {
        return "{"
                + "\"attemptId\":\"" + attemptId + "\","
                + "\"provider\":\"simulated\","
                + "\"idempotencyKey\":\"idem-1\","
                + "\"orderId\":\"" + orderId + "\","
                + "\"tenantId\":\"" + tenantId + "\","
                + "\"amount\":10.00,"
                + "\"currency\":\"ARS\","
                + "\"outcome\":\"APPROVED\","
                + "\"requestedAt\":\"2026-11-30T12:00:00Z\""
                + "}";
    }
}
