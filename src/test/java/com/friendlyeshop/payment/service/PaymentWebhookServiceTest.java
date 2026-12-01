package com.friendlyeshop.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.messaging.rabbit.model.dto.PaymentCommandMessage;
import com.friendlyeshop.payment.messaging.rabbit.publisher.PaymentCommandPublisher;
import com.friendlyeshop.payment.model.PaymentAttempt;
import com.friendlyeshop.payment.model.dto.PaymentWebhookRequest;
import com.friendlyeshop.payment.model.dto.PaymentWebhookResponse;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import com.friendlyeshop.payment.model.enums.PaymentStatus;
import com.friendlyeshop.payment.repository.PaymentAttemptRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentWebhookServiceTest {

    @Mock
    private PaymentAttemptRepository attemptRepository;

    @Mock
    private PaymentCommandPublisher commandPublisher;

    @Mock
    private PaymentAttempt attempt;

    private PaymentWebhookService service;

    @BeforeEach
    void setUp() {
        service = new PaymentWebhookService(attemptRepository, commandPublisher);
    }

    @Test
    void publishesCommandForPendingAttempt() {
        PaymentWebhookRequest request = request();
        when(attempt.getId()).thenReturn(UUID.randomUUID());
        when(attempt.getStatus()).thenReturn(PaymentStatus.PENDING);
        when(attempt.isPending()).thenReturn(true);
        when(attempt.getIdempotencyKey()).thenReturn(request.idempotencyKey());
        when(attempt.getOrderId()).thenReturn(request.orderId());
        when(attempt.getTenantId()).thenReturn(request.tenantId());
        when(attempt.getAmount()).thenReturn(request.amount());
        when(attempt.getCurrency()).thenReturn(request.currency());
        when(attemptRepository.findByIdempotencyKey(request.idempotencyKey()))
                .thenReturn(Optional.of(attempt));

        PaymentWebhookResponse response = service.accept("simulated", request);

        ArgumentCaptor<PaymentCommandMessage> captor =
                ArgumentCaptor.forClass(PaymentCommandMessage.class);
        verify(commandPublisher).publish(captor.capture());
        assertThat(captor.getValue().attemptId()).isEqualTo(attempt.getId());
        assertThat(captor.getValue().outcome()).isEqualTo(PaymentOutcome.APPROVED);
        assertThat(response.status()).isEqualTo("PENDING");
    }

    @Test
    void doesNotRepublishForTerminalAttempt() {
        PaymentWebhookRequest request = request();
        when(attempt.getId()).thenReturn(UUID.randomUUID());
        when(attempt.getStatus()).thenReturn(PaymentStatus.APPROVED);
        when(attempt.isPending()).thenReturn(false);
        when(attemptRepository.findByIdempotencyKey(request.idempotencyKey()))
                .thenReturn(Optional.of(attempt));

        PaymentWebhookResponse response = service.accept("simulated", request);

        verify(commandPublisher, never()).publish(any());
        assertThat(response.status()).isEqualTo("APPROVED");
    }

    private PaymentWebhookRequest request() {
        return new PaymentWebhookRequest(
                "idem-1",
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("25.50"),
                "ARS",
                PaymentOutcome.APPROVED,
                "provider-ref");
    }
}
