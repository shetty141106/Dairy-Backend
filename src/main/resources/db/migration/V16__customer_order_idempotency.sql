ALTER TABLE orders
    ADD COLUMN idempotency_key VARCHAR(128),
    ADD COLUMN request_hash VARCHAR(64);

CREATE UNIQUE INDEX uq_orders_idempotency_key
    ON orders(idempotency_key)
    WHERE idempotency_key IS NOT NULL;
