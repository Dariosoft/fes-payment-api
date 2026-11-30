package com.friendlyeshop.payment.messaging.rabbit.publisher;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class PaymentCommandDeadLetterPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

    private final PaymentCommandDeadLetterPublisher publisher =
            new PaymentCommandDeadLetterPublisher(rabbitTemplate, "payment.process.dlq");

    @Test
    void sendsToTheDeadLetterQueue() {
        Message message = new Message("{}".getBytes(), new MessageProperties());

        publisher.publish(message);

        verify(rabbitTemplate).send("", "payment.process.dlq", message);
    }
}
