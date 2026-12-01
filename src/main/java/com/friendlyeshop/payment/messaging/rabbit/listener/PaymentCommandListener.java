package com.friendlyeshop.payment.messaging.rabbit.listener;

import com.friendlyeshop.payment.messaging.rabbit.RetryAttempts;
import com.friendlyeshop.payment.messaging.rabbit.codec.PaymentCommandCodec;
import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.messaging.rabbit.publisher.PaymentCommandDeadLetterPublisher;
import com.friendlyeshop.payment.service.PaymentProcessingService;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentCommandListener {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentCommandListener.class);

    private final PaymentCommandCodec commandCodec;

    private final PaymentProcessingService processingService;

    private final PaymentCommandDeadLetterPublisher deadLetterPublisher;

    private final String retryQueue;

    public PaymentCommandListener(
            PaymentCommandCodec commandCodec,
            PaymentProcessingService processingService,
            PaymentCommandDeadLetterPublisher deadLetterPublisher,
            @Value("${app.payments.command-retry-queue:payment.process.retry}") String retryQueue) {
        this.commandCodec = commandCodec;
        this.processingService = processingService;
        this.deadLetterPublisher = deadLetterPublisher;
        this.retryQueue = retryQueue;
    }

    @RabbitListener(queues = "${app.payments.command-queue:payment.process}")
    public void onCommand(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            PaymentCommandMessage command = commandCodec.decode(message.getBody());
            processingService.processCommand(command);
            channel.basicAck(deliveryTag, false);
        } catch (RuntimeException exception) {
            handleFailure(message, channel, deliveryTag, exception);
        }
    }

    private void handleFailure(
            Message message, Channel channel, long deliveryTag, RuntimeException exception)
            throws IOException {
        int attempt = RetryAttempts.currentAttempt(message, retryQueue);
        if (attempt < RetryAttempts.MAX_ATTEMPTS) {
            LOG.warn(
                    "Payment command failed on attempt {} of {}; scheduling retry",
                    attempt, RetryAttempts.MAX_ATTEMPTS, exception);
            channel.basicNack(deliveryTag, false, false);
            return;
        }
        LOG.error(
                "Payment command exhausted {} attempts; moving message to the dead letter queue",
                RetryAttempts.MAX_ATTEMPTS, exception);
        deadLetterPublisher.publish(message);
        channel.basicAck(deliveryTag, false);
    }
}
