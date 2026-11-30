package com.friendlyeshop.payment.model.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentWebhookRequestValidationTest {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsAValidRequest() {
        assertThat(validator.validate(valid())).isEmpty();
    }

    @Test
    void rejectsBlankKeyAndInvalidCurrency() {
        PaymentWebhookRequest invalid = new PaymentWebhookRequest(
                " ",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "EUR",
                PaymentOutcome.APPROVED,
                null);

        assertThat(validator.validate(invalid)).hasSize(2);
    }

    @Test
    void rejectsNegativeAmount() {
        PaymentWebhookRequest invalid = new PaymentWebhookRequest(
                "idem-1",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("-1.00"),
                "ARS",
                PaymentOutcome.APPROVED,
                null);

        assertThat(validator.validate(invalid)).hasSize(1);
    }

    private PaymentWebhookRequest valid() {
        return new PaymentWebhookRequest(
                "idem-1",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "ARS",
                PaymentOutcome.APPROVED,
                "ref");
    }
}
