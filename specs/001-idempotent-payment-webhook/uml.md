# UML 001 — payment-api

## Secuencia del flujo principal

```mermaid
sequenceDiagram
  participant P as Proveedor
  participant C as PaymentWebhookController
  participant W as PaymentWebhookService
  participant R as RabbitMQ payments/payment.process
  participant L as PaymentCommandListener
  participant S as PaymentProcessingService
  participant DB as payment_attempts + outbox_messages/outbox_deliveries
  participant K as Kafka payments.events
  P->>C: POST /payments/webhooks/{provider}
  C->>W: accept(request)
  W->>DB: crea/recupera por idempotency_key
  W->>R: publica comando (confirm)
  W-->>C: 202 attemptId
  R->>L: comando
  L->>S: process(command)
  S->>DB: intento terminal + evento atómico
  S-->>L: ok
  L-->>R: ack
  Note over S,K: OutboxRelay (KAFKA) publica asíncrono
  S->>K: payment.approved / payment.rejected (key orderId)
```

## Estructura

```mermaid
classDiagram
  class PaymentWebhookController
  class PaymentWebhookService
  class PaymentCommandPublisher
  class PaymentCommandListener
  class PaymentProcessingService
  class PaymentProvider {
    <<interface>>
    +authorize(command) PaymentDecision
  }
  class SimulatedPaymentProvider
  class PaymentAttemptRepository
  class OutboxMessageRepository
  class OutboxDeliveryRepository
  class OutboxPublisher {
    <<interface>>
  }
  class KafkaOutboxPublisher
  class OutboxRelay
  PaymentWebhookController --> PaymentWebhookService
  PaymentWebhookService --> PaymentAttemptRepository
  PaymentWebhookService --> PaymentCommandPublisher
  PaymentCommandListener --> PaymentProcessingService
  PaymentProcessingService --> PaymentProvider
  PaymentProcessingService --> PaymentAttemptRepository
  PaymentProcessingService --> OutboxMessageRepository
  PaymentProcessingService --> OutboxDeliveryRepository
  OutboxRelay --> OutboxDeliveryRepository
  OutboxRelay --> OutboxPublisher
  KafkaOutboxPublisher ..|> OutboxPublisher
  SimulatedPaymentProvider ..|> PaymentProvider
```
