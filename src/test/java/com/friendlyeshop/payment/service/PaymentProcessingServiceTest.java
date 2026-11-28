package com.friendlyeshop.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.friendlyeshop.payment.client.PaymentDecision;
import com.friendlyeshop.payment.client.PaymentProvider;
import com.friendlyeshop.payment.exception.InvalidPaymentCommandException;
import com.friendlyeshop.payment.messaging.PaymentEventMetrics;
import com.friendlyeshop.payment.messaging.kafka.codec.PaymentEventCodec;
import com.friendlyeshop.payment.messaging.rabbit.model.PaymentCommandMessage;
import com.friendlyeshop.payment.model.PaymentAttempt;
import com.friendlyeshop.payment.model.PaymentOutbox;
import com.friendlyeshop.payment.model.enums.PaymentOutcome;
import com.friendlyeshop.payment.model.enums.PaymentStatus;
import com.friendlyeshop.payment.repository.PaymentAttemptRepository;
import com.friendlyeshop.payment.repository.PaymentOutboxRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentProcessingServiceTest {

    @Mock
    private PaymentAttemptRepository attemptRepository;

    @Mock
    private PaymentOutboxRepository outboxRepository;

    @Mock
    private PaymentProvider provider;

    @Mock
    private PaymentEventCodec eventCodec;

    @Mock
    private PaymentEventMetrics metrics;

    @Mock
    private PaymentAttempt attempt;

    private PaymentProcessingService service;

    private PaymentCommandMessage command;

    @BeforeEach
    void setUp() {
        service = new PaymentProcessingService(
                attemptRepository, outboxRepository, provider, eventCodec, metrics);
        command = new PaymentCommandMessage(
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

    @Test
    void approvesPendingAttemptAndQueuesEvent() {
        stubAttempt(true);
        when(provider.authorize(command)).thenReturn(new PaymentDecision(true, "ref", null));
        when(eventCodec.encode(any())).thenReturn("{\"eventType\":\"payment.approved\"}");

        service.processCommand(command);

        verify(attempt).approve(org.mockito.ArgumentMatchers.eq("ref"), org.mockito.ArgumentMatchers.any());
        verify(attemptRepository).save(attempt);
        ArgumentCaptor<PaymentOutbox> captor = ArgumentCaptor.forClass(PaymentOutbox.class);
        verify(outboxRepository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("payment.approved");
        verify(metrics).processed();
        verify(metrics).queued();
    }

    @Test
    void rejectsPendingAttemptWithReason() {
        stubAttempt(true);
        when(provider.authorize(command)).thenReturn(new PaymentDecision(false, "ref", "DECLINED"));
        when(eventCodec.encode(any())).thenReturn("{\"eventType\":\"payment.rejected\"}");

        service.processCommand(command);

        verify(attempt).reject(org.mockito.ArgumentMatchers.eq("DECLINED"), org.mockito.ArgumentMatchers.any());
        verify(metrics).processed();
    }

    @Test
    void ignoresTerminalAttemptWithoutDuplicatingOutbox() {
        stubAttempt(false);
        when(attempt.getId()).thenReturn(command.attemptId());
        when(outboxRepository.existsById(command.attemptId())).thenReturn(true);

        service.processCommand(command);

        verify(attemptRepository, never()).save(any());
        verify(outboxRepository, never()).save(any());
        verify(metrics).duplicate();
    }

    @Test
    void rejectsUnknownAttempt() {
        when(attemptRepository.findByIdForUpdate(command.attemptId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.processCommand(command))
                .isInstanceOf(InvalidPaymentCommandException.class);
    }

    private void stubAttempt(boolean pending) {
        lenient().when(attemptRepository.findByIdForUpdate(command.attemptId()))
                .thenReturn(Optional.of(attempt));
        lenient().when(attempt.isPending()).thenReturn(pending);
        lenient().when(attempt.getId()).thenReturn(command.attemptId());
        lenient().when(attempt.getOrderId()).thenReturn(command.orderId());
        lenient().when(attempt.getTenantId()).thenReturn(command.tenantId());
        lenient().when(attempt.getProvider()).thenReturn(command.provider());
        lenient().when(attempt.getProviderReference()).thenReturn(command.providerReference());
        lenient().when(attempt.getAmount()).thenReturn(command.amount());
        lenient().when(attempt.getCurrency()).thenReturn(command.currency());
        lenient().when(attempt.getStatus()).thenReturn(PaymentStatus.APPROVED);
        lenient().when(attempt.getUpdatedAt()).thenReturn(Instant.now());
    }
}
