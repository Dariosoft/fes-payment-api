package com.friendlyeshop.payment.messaging;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventMetrics {

    private final Counter processed;

    private final Counter duplicates;

    private final Counter queued;

    public PaymentEventMetrics(MeterRegistry registry) {
        this.processed = Counter.builder("payments_processed_total")
                .description("Payment commands processed to a terminal state")
                .register(registry);
        this.duplicates = Counter.builder("payments_duplicate_commands_total")
                .description("Payment commands received for an already terminal attempt")
                .register(registry);
        this.queued = Counter.builder("payments_events_queued_total")
                .description("Payment events stored in the outbox")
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
}
