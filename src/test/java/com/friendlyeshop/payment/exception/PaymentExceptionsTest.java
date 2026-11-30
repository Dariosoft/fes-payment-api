package com.friendlyeshop.payment.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PaymentExceptionsTest {

    @Test
    void paymentPublishExceptionKeepsMessageAndCause() {
        PaymentPublishException simple = new PaymentPublishException("boom");
        RuntimeException cause = new RuntimeException("root");
        PaymentPublishException wrapped = new PaymentPublishException("boom", cause);

        assertThat(simple).hasMessage("boom");
        assertThat(wrapped).hasMessage("boom").hasCause(cause);
    }

    @Test
    void invalidPaymentCommandExceptionKeepsMessageAndCause() {
        InvalidPaymentCommandException simple = new InvalidPaymentCommandException("bad");
        RuntimeException cause = new RuntimeException("root");
        InvalidPaymentCommandException wrapped = new InvalidPaymentCommandException("bad", cause);

        assertThat(simple).hasMessage("bad");
        assertThat(wrapped).hasMessage("bad").hasCause(cause);
    }
}
