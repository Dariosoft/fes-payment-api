# Plan 001 — Webhook idempotente, comando RabbitMQ y eventos Kafka

## Enfoque
Arquitectura Layered bajo `com.friendlyeshop.payment`. Se agregan `spring-kafka` y
`spring-boot-kafka` (mismo par que order-api). Flyway V2 amplía `payment_attempts` y crea
`payment_outbox`.

## Persistencia (RF-7, RF-8, RF-9, RF-15)
- `V2__add_payment_outbox.sql`: `payment_attempts` suma `reason`, `updated_at` y un check de estado
  (`PENDING`, `APPROVED`, `REJECTED`); se crea `payment_outbox` con event_id, order_id, event_type,
  payload jsonb, status (`PENDING`/`PUBLISHED`), attempts, next_attempt_at, occurred_at/published_at.
- `model/PaymentAttempt` (id, orderId, tenantId, provider, providerReference, status, idempotencyKey,
  amount, currency, reason, createdAt, updatedAt) y `model/enums/PaymentStatus`.
- `model/PaymentOutbox` con fábrica `pending(...)`.
- `repository/PaymentAttemptRepository` (findByIdempotencyKey, findByIdForUpdate) y
  `repository/PaymentOutboxRepository` (findReadyToPublish, markPublished, recordFailure, count).

## Webhook como comando (RF-1–RF-6)
- `model/dto/PaymentWebhookRequest` con Bean Validation; `model/dto/PaymentWebhookResponse`.
- `controller/PaymentWebhookController` en `POST /webhooks/{provider}` (el prefijo `/payments` lo
  aporta `ApiPathConfig`).
- `service/PaymentWebhookService`: valida, busca por `idempotencyKey`, crea el intento `PENDING`
  si no existe, y publica el comando con confirmación. Terminal devuelve el mismo intento sin
  republicar. Broker sin confirmar → `503` (excepción mapeada en `exception/`).
- `messaging/rabbit/publisher/PaymentCommandPublisher` (exchange `payments`, routing
  `payment.process`, `CorrelationData` + timeout, `mandatory`).
- `messaging/rabbit/model/PaymentCommandMessage` y `codec/PaymentCommandCodec`.

## Consumo con reintentos y DLQ (RF-7–RF-13)
- `messaging/rabbit/listener/PaymentCommandListener` sobre `payment.process` con ack manual.
- `service/PaymentProcessingService`: carga el intento por id; si es terminal republica el evento
  almacenado y confirma; si está `PENDING` consulta `client/PaymentProvider`.
- `client/PaymentProvider` + `client/SimulatedPaymentProvider` (deriva `APPROVED`/`REJECTED` del
  `outcome` del comando).
- `messaging/rabbit/RetryAttempts` (cuenta muertes en `payment.process.retry`, máximo 5) y
  `messaging/rabbit/publisher/PaymentCommandDeadLetterPublisher` (`payment.process.dlq`).

## Eventos Kafka con outbox (RF-10, RF-11, RF-14)
- `messaging/kafka/model/PaymentEvent`, `codec/PaymentEventCodec`.
- `messaging/kafka/publisher/KafkaPaymentEventPublisher` (topic `payments.events`, key `orderId`).
- `messaging/kafka/PaymentOutboxRelay` programado con backoff acotado y métricas.
- `messaging/PaymentEventMetrics` (procesados, duplicados, pendientes, fallos).

## Configuración y compatibilidad (RF-16)
- `application.yaml`: publisher confirms, listener manual, Kafka producer idempotente y propiedades
  `app.payments.*`; se conservan datasource, actuator, probes y `/payments`.

## Pruebas
- Web: 202, 400, 503 y duplicado.
- Servicio: idempotencia, aprobado, rechazado, comando duplicado.
- Listener: ack, reintento y DLQ tras 5 intentos.
- Outbox: publica, falla y reprograma.
- `./mvnw verify` (Checkstyle incluido).
