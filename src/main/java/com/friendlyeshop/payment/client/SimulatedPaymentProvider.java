package com.friendlyeshop.payment.client;

import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import org.springframework.stereotype.Component;

@Component
public class SimulatedPaymentProvider implements PaymentProvider {

    private static final String REJECTION_REASON = "SIMULATED_REJECTION";

    @Override
    public PaymentDecision authorize(PaymentCommandMessage command) {
        if (command.outcome() == PaymentOutcome.APPROVED) {
            String reference = command.providerReference() == null
                    ? "sim-" + command.attemptId()
                    : command.providerReference();
            return new PaymentDecision(true, reference, null);
        }
        return new PaymentDecision(false, command.providerReference(), REJECTION_REASON);
    }
}
