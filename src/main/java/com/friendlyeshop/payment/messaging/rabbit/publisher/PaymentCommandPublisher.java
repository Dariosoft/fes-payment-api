package com.friendlyeshop.payment.messaging.rabbit.publisher;

import com.friendlyeshop.payment.exception.PaymentPublishException;
import com.friendlyeshop.payment.messaging.rabbit.codec.PaymentCommandCodec;
import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentCommandPublisher {

    private static final String CONTENT_TYPE = "application/json";

    private static final String CONTENT_ENCODING = "UTF-8";

    private final RabbitTemplate rabbitTemplate;

    private final PaymentCommandCodec commandCodec;

    private final String exchange;

    private final String routingKey;

    private final long confirmTimeoutMs;

    public PaymentCommandPublisher(
            RabbitTemplate rabbitTemplate,
            PaymentCommandCodec commandCodec,
            @Value("${app.payments.command-exchange:payments}") String exchange,
            @Value("${app.payments.command-routing-key:payment.process}") String routingKey,
            @Value("${app.payments.confirm-timeout-ms:5000}") long confirmTimeoutMs) {
        this.rabbitTemplate = rabbitTemplate;
        this.commandCodec = commandCodec;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.confirmTimeoutMs = confirmTimeoutMs;
    }

    public void publish(PaymentCommandMessage command) {
        CorrelationData correlation = new CorrelationData(command.attemptId().toString());
        try {
            rabbitTemplate.send(exchange, routingKey, buildMessage(command), correlation);
        } catch (AmqpException exception) {
            throw new PaymentPublishException("Broker unavailable: " + exception.getMessage(), exception);
        }
        awaitConfirmation(correlation);
    }

    private Message buildMessage(PaymentCommandMessage command) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(CONTENT_TYPE);
        properties.setContentEncoding(CONTENT_ENCODING);
        properties.setMessageId(command.attemptId().toString());
        properties.setType("payment.process");
        byte[] body = commandCodec.encode(command).getBytes(StandardCharsets.UTF_8);
        return new Message(body, properties);
    }

    private void awaitConfirmation(CorrelationData correlation) {
        try {
            CorrelationData.Confirm confirm = correlation.getFuture()
                    .get(confirmTimeoutMs, TimeUnit.MILLISECONDS);
            if (!confirm.isAck()) {
                throw new PaymentPublishException("Broker rejected command: " + confirm.getReason());
            }
            if (correlation.getReturned() != null) {
                throw new PaymentPublishException(
                        "Command was returned: " + correlation.getReturned().getReplyText());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new PaymentPublishException("Interrupted while awaiting broker confirmation", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new PaymentPublishException("Broker did not confirm command", exception);
        }
    }
}
