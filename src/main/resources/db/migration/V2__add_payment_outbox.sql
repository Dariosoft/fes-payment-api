ALTER TABLE payment_attempts
    ADD COLUMN tenant_id UUID NULL,
    ADD COLUMN amount NUMERIC(19, 2) NULL,
    ADD COLUMN currency VARCHAR(3) NULL,
    ADD COLUMN reason VARCHAR(60) NULL,
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

UPDATE payment_attempts SET tenant_id = '00000000-0000-0000-0000-000000000000' WHERE tenant_id IS NULL;
UPDATE payment_attempts SET amount = 0 WHERE amount IS NULL;
UPDATE payment_attempts SET currency = 'ARS' WHERE currency IS NULL;

ALTER TABLE payment_attempts ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE payment_attempts ALTER COLUMN amount SET NOT NULL;
ALTER TABLE payment_attempts ALTER COLUMN currency SET NOT NULL;

ALTER TABLE payment_attempts
    ADD CONSTRAINT payment_attempts_currency_check CHECK (currency IN ('ARS', 'USD')),
    ADD CONSTRAINT payment_attempts_amount_check CHECK (amount >= 0),
    ADD CONSTRAINT payment_attempts_status_check CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'));

CREATE TABLE outbox_messages (
    message_id UUID PRIMARY KEY,
    event_type VARCHAR(50) NOT NULL,
    aggregate_id UUID NOT NULL,
    payload JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX outbox_messages_aggregate_id_idx ON outbox_messages (aggregate_id);

CREATE TABLE outbox_deliveries (
    message_id UUID NOT NULL REFERENCES outbox_messages (message_id) ON DELETE CASCADE,
    broker VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT outbox_deliveries_pk PRIMARY KEY (message_id, broker),
    CONSTRAINT outbox_deliveries_broker_check CHECK (broker IN ('RABBIT', 'KAFKA')),
    CONSTRAINT outbox_deliveries_status_check CHECK (status IN ('PENDING', 'PUBLISHED'))
);

CREATE INDEX outbox_deliveries_pending_idx
    ON outbox_deliveries (broker, status, next_attempt_at);
