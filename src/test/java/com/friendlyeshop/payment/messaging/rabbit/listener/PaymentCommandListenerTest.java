package com.friendlyeshop.payment.messaging.rabbit.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.messaging.rabbit.codec.PaymentCommandCodec;
import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.messaging.rabbit.publisher.PaymentCommandDeadLetterPublisher;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import com.friendlyeshop.payment.service.PaymentProcessingService;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

@ExtendWith(MockitoExtension.class)
class PaymentCommandListenerTest {

    private static final String RETRY_QUEUE = "payment.process.retry";

    @Mock
    private PaymentCommandCodec codec;

    @Mock
    private PaymentProcessingService processingService;

    @Mock
    private PaymentCommandDeadLetterPublisher deadLetterPublisher;

    @Mock
    private Channel channel;

    private PaymentCommandListener listener;

    @BeforeEach
    void setUp() {
        listener = new PaymentCommandListener(codec, processingService, deadLetterPublisher, RETRY_QUEUE);
    }

    @Test
    void acknowledgesProcessedCommand() throws IOException {
        Message message = message();
        when(codec.decode(message.getBody())).thenReturn(command());

        listener.onCommand(message, channel);

        verify(processingService).processCommand(any());
        verify(channel).basicAck(7L, false);
    }

    @Test
    void nacksForRetryBeforeMaxAttempts() throws IOException {
        Message message = message();
        when(codec.decode(message.getBody())).thenThrow(new RuntimeException("boom"));

        listener.onCommand(message, channel);

        verify(channel).basicNack(7L, false, false);
        verify(deadLetterPublisher, never()).publish(any());
    }

    @Test
    void deadLettersAfterMaxAttempts() throws IOException {
        Message message = messageWithRetries(5);
        when(codec.decode(message.getBody())).thenThrow(new RuntimeException("boom"));

        listener.onCommand(message, channel);

        verify(deadLetterPublisher).publish(message);
        verify(channel).basicAck(7L, false);
    }

    @Test
    void nacksWhenServiceFails() throws IOException {
        Message message = message();
        when(codec.decode(message.getBody())).thenReturn(command());
        doThrow(new RuntimeException("boom")).when(processingService).processCommand(any());

        listener.onCommand(message, channel);

        verify(channel).basicNack(7L, false, false);
    }

    private Message message() {
        return new Message("{}".getBytes(), properties());
    }

    private Message messageWithRetries(long count) {
        MessageProperties properties = properties();
        properties.setHeader("x-death", List.of(Map.of("queue", RETRY_QUEUE, "count", count)));
        return new Message("{}".getBytes(), properties);
    }

    private MessageProperties properties() {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(7L);
        return properties;
    }

    private PaymentCommandMessage command() {
        return new PaymentCommandMessage(
                UUID.randomUUID(),
                "simulated",
                "idem-1",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "ARS",
                PaymentOutcome.APPROVED,
                "ref",
                Instant.now());
    }
}
