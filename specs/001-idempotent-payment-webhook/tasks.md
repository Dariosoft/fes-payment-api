# Tasks 001 — Webhook idempotente, comando y eventos

- [ ] T1. Agregar dependencias `spring-kafka` y `spring-boot-kafka` y configurar `application.yaml` (RF-10, RF-11, RF-16). Done when: `./mvnw -q compile` compila y el contexto de test arranca.
- [ ] T2. Crear `V2__add_payment_outbox.sql` y entidades/enums `PaymentAttempt`, `PaymentOutbox`, `PaymentStatus` (RF-7, RF-8, RF-9, RF-15). Done when: `./mvnw -q test` valida el esquema.
- [ ] T3. Implementar DTOs con validación y `PaymentWebhookController` (RF-1, RF-2, RF-3). Done when: test web devuelve 202/400.
- [ ] T4. Implementar `PaymentCommandPublisher` con confirms y `PaymentWebhookService` idempotente (RF-4, RF-5, RF-6). Done when: broker sin confirmar devuelve 503 y el duplicado reutiliza el intento.
- [ ] T5. Implementar `PaymentProvider`/`SimulatedPaymentProvider` y `PaymentProcessingService` (RF-7, RF-8, RF-9). Done when: aprobado y rechazado persisten intento terminal y su evento.
- [ ] T6. Implementar `PaymentCommandListener`, reintentos y DLQ (RF-12, RF-13). Done when: falla 5 veces y termina en `payment.process.dlq`.
- [ ] T7. Implementar `KafkaPaymentEventPublisher`, `PaymentOutboxRelay` y métricas (RF-10, RF-11, RF-14). Done when: con Kafka caído el evento queda pendiente y se publica al volver.
- [ ] T8. Pruebas completas y `./mvnw verify` (RF-1–RF-16). Done when: Checkstyle y tests en verde.
