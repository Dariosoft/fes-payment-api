package com.friendlyeshop.payment.client;

import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;

public interface PaymentProvider {

    PaymentDecision authorize(PaymentCommandMessage command);
}
