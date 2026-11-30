# Spec 001 — Webhook de pago idempotente con comando RabbitMQ y eventos Kafka

## Contexto y objetivo

`payment-api` es la fuente de verdad de los intentos de pago y de su idempotencia, pero hoy solo
expone un placeholder. La Fase 3 del proceso de venta asíncrono necesita que la notificación de un
proveedor de pagos entre como comando, se procese con reintentos y DLQ, y salga como evento de
dominio para que el pedido reaccione. Este corte implementa un proveedor genérico y simulado
(Mercado Pago sigue diferido) y garantiza que una notificación repetida nunca cree un segundo cobro
ni pierda el resultado si Kafka está caído.

## Usuarios / actores

- Proveedor de pagos genérico, que envía el webhook.
- `order-api`, que consume `payment.approved` / `payment.rejected`.
- `infra`, que declara la topología y el topic.
- Equipo de operaciones, que monitorea intentos, reintentos, DLQ y outbox.

## Historias de usuario

- H1: Como proveedor quiero notificar un pago una o más veces sin que se cobre dos veces.
- H2: Como negocio quiero que un resultado de pago no se pierda si Kafka está caído.
- H3: Como operador quiero reintentos acotados y una DLQ para diagnosticar fallos.
- H4: Como `order-api` quiero recibir el resultado del pago como evento en Kafka.

## Requisitos funcionales (criterios de aceptación en EARS)

- RF-1: CUANDO un proveedor envíe un webhook válido a `POST /payments/webhooks/{provider}`, EL SISTEMA responderá `202` con el identificador del intento y su estado.
- RF-2: EL SISTEMA exigirá `idempotencyKey` no vacía, `orderId` y `tenantId` UUID, `amount` mayor o igual que 0, `currency` `ARS` o `USD` y `outcome` `APPROVED` o `REJECTED`.
- RF-3: SI el webhook incumple una regla de validación, ENTONCES EL SISTEMA responderá `400` sin registrar el intento ni publicar el comando.
- RF-4: CUANDO llegue un webhook con una `idempotencyKey` ya registrada, EL SISTEMA devolverá el mismo intento y no creará uno nuevo.
- RF-5: CUANDO acepte un webhook, EL SISTEMA publicará un comando en el exchange `payments` con routing key `payment.process` y esperará la confirmación del broker.
- RF-6: SI el broker no confirma la publicación del comando, ENTONCES EL SISTEMA responderá `503` y no dará el intento por procesado.
- RF-7: CUANDO consuma el comando, EL SISTEMA creará o recuperará el intento usando `idempotency_key` como clave única y consultará al proveedor.
- RF-8: CUANDO el proveedor apruebe, EL SISTEMA marcará el intento `APPROVED` y almacenará su evento `payment.approved` de forma atómica con el intento.
- RF-9: CUANDO el proveedor rechace, EL SISTEMA marcará el intento `REJECTED` con su motivo y almacenará su evento `payment.rejected` de forma atómica con el intento.
- RF-10: EL SISTEMA publicará los eventos almacenados en el topic Kafka `payments.events` con key `orderId`, con garantía al menos una vez.
- RF-11: SI Kafka no está disponible, ENTONCES EL SISTEMA conservará el evento pendiente y lo publicará cuando vuelva, sin descartarlo.
- RF-12: SI un comando se reentrega para un intento ya terminal, ENTONCES EL SISTEMA republicará el evento almacenado y confirmará el mensaje sin volver a procesar el cobro.
- RF-13: SI el procesamiento de un comando falla, ENTONCES EL SISTEMA no confirmará el mensaje mientras queden reintentos; agotados 5 intentos, lo enviará a `payment.process.dlq` y confirmará la recepción.
- RF-14: EL SISTEMA incluirá en el evento Kafka `eventId`, `eventType`, `occurredAt`, `orderId`, `tenantId`, `attemptId`, `provider`, `providerReference`, `amount`, `currency` y `reason`.
- RF-15: EL SISTEMA solo persistirá datos en la base `payments`.
- RF-16: EL SISTEMA conservará `/payments`, los health checks, las métricas y las variables de entorno usadas por Kubernetes.

## Requisitos no funcionales

- Atomicidad entre el intento terminal y su evento de salida.
- Idempotencia real ante webhooks duplicados, concurrentes y reentregas de comandos.
- Publicación at-least-once con duplicados tolerados por los consumidores.
- Sin pérdida de eventos por indisponibilidad de Kafka.
- Reintentos de 30 s con máximo 5 intentos y DLQ de 14 días en `payment.process`.
- Observabilidad de intentos, publicaciones fallidas y eventos pendientes.
- El proveedor es genérico y simulado; no se incorpora Mercado Pago.

## Casos límite

- Webhook repetido con la misma `idempotencyKey`: mismo intento, sin segundo cobro.
- Dos webhooks concurrentes con la misma `idempotencyKey`: uno gana y el otro devuelve el mismo intento.
- Broker caído al recibir el webhook: `503`; el proveedor reintenta.
- Kafka caído al procesar: intento terminal y evento pendiente que se publica al volver.
- Reinicio del servicio con eventos pendientes: se reanudan.
- Comando reentregado tras éxito: republica el evento y confirma.
- Comando con JSON inválido o campos incompletos: reintenta y termina en DLQ.
- `outcome` desconocido: se rechaza la validación sin procesar.
- Publicación duplicada a Kafka: admisible.

## Fuera de alcance

- Pedidos, stock, catálogo, cuentas y sus tablas.
- Decidir el estado del pedido.
- Declarar exchanges, colas, bindings, TTL, DLQ o topics; pertenecen a `infra`.
- Mercado Pago, su SDK, webhooks reales y credenciales.
- Reembolsos, pagos parciales, cuotas y conciliación.
- Cambiar el contrato HTTP existente más allá de agregar el webhook.

## Criterios de finalización

- Todos los RF con test automatizado en verde y `./mvnw verify` en verde.
- Demo: webhook válido responde 202 y publica el comando; duplicado no duplica el intento; broker caído devuelve 503; con Kafka caído el evento queda pendiente y se publica al volver; un comando fallido agota 5 intentos y termina en la DLQ.

## Dudas abiertas

Ninguna.

## Decisiones resueltas

- Proveedor genérico simulado; Mercado Pago diferido.
- El webhook publica un comando a RabbitMQ y responde 202 sin esperar el resultado.
- Los eventos `payment.approved` / `payment.rejected` salen por el topic Kafka `payments.events` con key `orderId`.
- El intento es terminal en `APPROVED` o `REJECTED` y es idempotente por `idempotency_key`.
