CREATE TABLE orders (
                        id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        order_no         VARCHAR(40) NOT NULL UNIQUE,
                        branch_id        BIGINT NOT NULL REFERENCES branches(id),
                        customer_id      BIGINT NOT NULL REFERENCES customers(user_id),
                        address_id       BIGINT NOT NULL REFERENCES customer_addresses(id),
                        address_snapshot JSONB NOT NULL,
                        order_type       VARCHAR(30) NOT NULL CHECK (order_type IN ('ONE_TIME', 'SUBSCRIPTION')),
                        subscription_id  BIGINT,
                        delivery_date    DATE NOT NULL,
                        slot_id          BIGINT NOT NULL REFERENCES delivery_slots(id),
                        status           VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN (
                                                                                                    'SCHEDULED', 'ASSIGNED', 'OUT_FOR_DELIVERY',
                                                                                                    'DELIVERED', 'FAILED', 'CANCELLED', 'RETURNED')),
                        payment_status   VARCHAR(30) NOT NULL DEFAULT 'UNPAID' CHECK (payment_status IN (
                                                                                                         'UNPAID', 'PARTIAL', 'PAID', 'REFUNDED')),
                        payment_mode     VARCHAR(30) NOT NULL DEFAULT 'POSTPAID' CHECK (payment_mode IN (
                                                                                                         'PREPAID', 'POSTPAID', 'COD', 'ONLINE')),
                        subtotal         NUMERIC(12, 2) NOT NULL DEFAULT 0,
                        tax_amount       NUMERIC(12, 2) NOT NULL DEFAULT 0,
                        delivery_fee     NUMERIC(12, 2) NOT NULL DEFAULT 0,
                        discount         NUMERIC(12, 2) NOT NULL DEFAULT 0,
                        total_amount     NUMERIC(12, 2) NOT NULL DEFAULT 0,
                        stock_shortage   BOOLEAN NOT NULL DEFAULT FALSE,
                        cancel_reason    TEXT,
                        cancelled_by     BIGINT,
                        placed_via       VARCHAR(30) NOT NULL DEFAULT 'APP' CHECK (placed_via IN ('APP', 'ADMIN', 'SCHEDULER')),
                        version          BIGINT NOT NULL DEFAULT 0,
                        created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        created_by       BIGINT,
                        updated_by       BIGINT
);
CREATE INDEX idx_orders_branch_date ON orders(branch_id, delivery_date);
CREATE INDEX idx_orders_customer_id ON orders(customer_id);
CREATE INDEX idx_orders_status ON orders(status);
-- Guarantees no duplicate generated subscription orders for the same date
CREATE UNIQUE INDEX uq_orders_subscription_date
    ON orders(subscription_id, delivery_date)
    WHERE subscription_id IS NOT NULL;

CREATE TABLE order_items (
                             id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             order_id              BIGINT NOT NULL REFERENCES orders(id),
                             variant_id            BIGINT NOT NULL REFERENCES product_variants(id),
                             product_name_snapshot VARCHAR(200) NOT NULL,
                             quantity              NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
                             unit_price            NUMERIC(12, 2) NOT NULL,
                             tax_percent           NUMERIC(5, 2) NOT NULL DEFAULT 0,
                             line_total            NUMERIC(12, 2) NOT NULL,
                             delivered_qty         NUMERIC(12, 3) NOT NULL DEFAULT 0
);
CREATE INDEX idx_order_items_order_id ON order_items(order_id);

CREATE TABLE order_status_history (
                                      id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                      order_id    BIGINT NOT NULL REFERENCES orders(id),
                                      from_status VARCHAR(30),
                                      to_status   VARCHAR(30) NOT NULL,
                                      reason      TEXT,
                                      changed_by  BIGINT,
                                      changed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_order_history_order_id ON order_status_history(order_id);