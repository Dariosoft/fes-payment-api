package com.friendlyeshop.payment.messaging.rabbit.publisher;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentCommandDeadLetterPublisher {

    private final RabbitTemplate rabbitTemplate;

    private final String deadLetterQueue;

    public PaymentCommandDeadLetterPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${app.payments.command-dlq:payment.process.dlq}") String deadLetterQueue) {
        this.rabbitTemplate = rabbitTemplate;
        this.deadLetterQueue = deadLetterQueue;
    }

    public void publish(Message message) {
        rabbitTemplate.send("", deadLetterQueue, message);
    }
}
