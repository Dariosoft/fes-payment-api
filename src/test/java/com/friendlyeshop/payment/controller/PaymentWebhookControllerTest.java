package com.friendlyeshop.payment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.model.dto.PaymentWebhookRequest;
import com.friendlyeshop.payment.model.dto.PaymentWebhookResponse;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import com.friendlyeshop.payment.service.PaymentWebhookService;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentWebhookControllerTest {

    @Mock
    private PaymentWebhookService webhookService;

    @InjectMocks
    private PaymentWebhookController controller;

    @Test
    void delegatesToService() {
        PaymentWebhookRequest request = new PaymentWebhookRequest(
                "idem-1",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                "USD",
                PaymentOutcome.APPROVED,
                null);
        PaymentWebhookResponse response = new PaymentWebhookResponse(UUID.randomUUID(), "PENDING");
        when(webhookService.accept("simulated", request)).thenReturn(response);

        PaymentWebhookResponse result = controller.receive("simulated", request);

        assertThat(result).isEqualTo(response);
    }
}
