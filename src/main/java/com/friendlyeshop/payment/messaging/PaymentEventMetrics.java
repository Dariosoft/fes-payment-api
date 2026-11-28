package com.friendlyeshop.payment.messaging;

import com.friendlyeshop.payment.model.enums.PaymentOutboxStatus;
import com.friendlyeshop.payment.repository.PaymentOutboxRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventMetrics {

    private final Counter processed;

    private final Counter duplicates;

    private final Counter queued;

    private final Counter publishFailures;

    public PaymentEventMetrics(MeterRegistry registry, PaymentOutboxRepository outboxRepository) {
        this.processed = Counter.builder("payments_processed_total")
                .description("Payment commands processed to a terminal state")
                .register(registry);
        this.duplicates = Counter.builder("payments_duplicate_commands_total")
                .description("Payment commands received for an already terminal attempt")
                .register(registry);
        this.queued = Counter.builder("payments_events_queued_total")
                .description("Payment events stored in the outbox")
                .register(registry);
        this.publishFailures = Counter.builder("payments_kafka_publish_failures_total")
                .description("Outbox publish attempts that were not confirmed by Kafka")
                .register(registry);
        Gauge.builder(
                        "payments_outbox_pending_count",
                        outboxRepository,
                        repository -> repository.countByStatus(PaymentOutboxStatus.PENDING))
                .description("Payment events still pending publication to Kafka")
                .register(registry);
    }

    public void processed() {
        processed.increment();
    }

    public void duplicate() {
        duplicates.increment();
    }

    public void queued() {
        queued.increment();
    }

    public void publishFailed() {
        publishFailures.increment();
    }
}
