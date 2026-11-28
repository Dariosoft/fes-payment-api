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

CREATE TABLE payment_outbox (
    event_id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    occurred_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT payment_outbox_status_check CHECK (status IN ('PENDING', 'PUBLISHED'))
);

CREATE INDEX payment_outbox_pending_idx ON payment_outbox (status, next_attempt_at);
