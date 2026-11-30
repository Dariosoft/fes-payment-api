package com.friendlyeshop.payment.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

class RabbitConfigTest {

    @Test
    void configuresMandatoryTemplateAndHandlesReturnedMessages() {
        RabbitTemplate template = new RabbitConfig().rabbitTemplate(mock(ConnectionFactory.class));

        assertThat(template.isMandatoryFor(new Message(new byte[0]))).isTrue();
        RabbitTemplate.ReturnsCallback callback =
                (RabbitTemplate.ReturnsCallback) ReflectionTestUtils.getField(template, "returnsCallback");
        assertThat(callback).isNotNull();
        callback.returnedMessage(new ReturnedMessage(
                new Message(new byte[0]), 312, "NO_ROUTE", "orders", "order.placed"));
    }
}
