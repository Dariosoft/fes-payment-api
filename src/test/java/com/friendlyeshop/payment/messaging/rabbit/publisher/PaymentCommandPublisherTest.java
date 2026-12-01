package com.friendlyeshop.payment.messaging.rabbit.publisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.exception.PaymentPublishException;
import com.friendlyeshop.payment.messaging.rabbit.codec.PaymentCommandCodec;
import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class PaymentCommandPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    private final PaymentCommandCodec commandCodec = mock(PaymentCommandCodec.class);

    private PaymentCommandPublisher publisher;

    private PaymentCommandMessage command;

    @BeforeEach
    void setUp() {
        publisher = new PaymentCommandPublisher(
                rabbitTemplate, commandCodec, "payments", "payment.process", 1000);
        command = new PaymentCommandMessage(
                UUID.randomUUID(),
                "simulated",
                "idem-1",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "ARS",
                PaymentOutcome.APPROVED,
                "ref",
                Instant.parse("2026-11-30T12:00:00Z"));
        when(commandCodec.encode(command)).thenReturn("{}");
    }

    @Test
    void publishesWithBrokerConfirmation() {
        completeSend(new CorrelationData.Confirm(true, null), null);

        publisher.publish(command);

        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(
                eq("payments"),
                eq("payment.process"),
                messageCaptor.capture(),
                any(CorrelationData.class));
        Message sent = messageCaptor.getValue();
        assertThat(sent.getMessageProperties().getMessageId())
                .isEqualTo(command.attemptId().toString());
        assertThat(sent.getMessageProperties().getType()).isEqualTo("payment.process");
        assertThat(sent.getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat(new String(sent.getBody(), StandardCharsets.UTF_8)).isEqualTo("{}");
    }

    @Test
    void throwsWhenBrokerNacks() {
        completeSend(new CorrelationData.Confirm(false, "nack"), null);

        assertThatThrownBy(() -> publisher.publish(command))
                .isInstanceOf(PaymentPublishException.class)
                .hasMessageContaining("rejected");
    }

    @Test
    void throwsWhenMessageIsReturned() {
        ReturnedMessage returned =
                new ReturnedMessage(new Message(new byte[0]), 312, "NO_ROUTE", "payments", "payment.process");
        completeSend(new CorrelationData.Confirm(true, null), returned);

        assertThatThrownBy(() -> publisher.publish(command))
                .isInstanceOf(PaymentPublishException.class)
                .hasMessageContaining("returned");
    }

    @Test
    void throwsWhenBrokerIsUnavailable() {
        doThrow(new AmqpException("down")).when(rabbitTemplate).send(
                anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        assertThatThrownBy(() -> publisher.publish(command))
                .isInstanceOf(PaymentPublishException.class)
                .hasMessageContaining("Broker unavailable");
    }

    @Test
    void throwsWhenConfirmationTimesOut() {
        doNothing().when(rabbitTemplate).send(
                anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        PaymentCommandPublisher shortTimeout = new PaymentCommandPublisher(
                rabbitTemplate, commandCodec, "payments", "payment.process", 5);

        assertThatThrownBy(() -> shortTimeout.publish(command))
                .isInstanceOf(PaymentPublishException.class)
                .hasMessageContaining("did not confirm");
    }

    @Test
    void throwsWhenInterruptedWhileAwaitingConfirmation() {
        doNothing().when(rabbitTemplate).send(
                anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        PaymentCommandPublisher shortTimeout = new PaymentCommandPublisher(
                rabbitTemplate, commandCodec, "payments", "payment.process", 1000);
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> shortTimeout.publish(command))
                    .isInstanceOf(PaymentPublishException.class)
                    .hasMessageContaining("Interrupted");
        } finally {
            assertThat(Thread.interrupted()).isTrue();
        }
    }

    private void completeSend(CorrelationData.Confirm confirm, ReturnedMessage returned) {
        doAnswer(invocation -> {
            CorrelationData correlation = invocation.getArgument(3);
            if (returned != null) {
                correlation.setReturned(returned);
            }
            correlation.getFuture().complete(confirm);
            return null;
        }).when(rabbitTemplate).send(
                anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }
}
