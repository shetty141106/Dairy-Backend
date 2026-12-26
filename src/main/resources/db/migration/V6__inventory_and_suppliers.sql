-- Suppliers & Procurement
CREATE TABLE suppliers (
                           id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           user_id       BIGINT REFERENCES users(id),
                           name          VARCHAR(150) NOT NULL,
                           phone         VARCHAR(20) NOT NULL,
                           email         VARCHAR(150),
                           address       TEXT,
                           gst_no        VARCHAR(30),
                           supplier_type VARCHAR(30) NOT NULL CHECK (supplier_type IN ('RAW_MILK', 'PRODUCTS')),
                           status        VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                           created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           created_by    BIGINT,
                           updated_by    BIGINT
);

CREATE TABLE purchases (
                           id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           purchase_no   VARCHAR(40) NOT NULL UNIQUE,
                           branch_id     BIGINT NOT NULL REFERENCES branches(id),
                           supplier_id   BIGINT NOT NULL REFERENCES suppliers(id),
                           invoice_no    VARCHAR(60),
                           purchase_date DATE NOT NULL,
                           status        VARCHAR(30) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'RECEIVED', 'CANCELLED')),
                           subtotal      NUMERIC(12, 2) NOT NULL DEFAULT 0,
                           tax_amount    NUMERIC(12, 2) NOT NULL DEFAULT 0,
                           total_amount  NUMERIC(12, 2) NOT NULL DEFAULT 0,
                           paid_amount   NUMERIC(12, 2) NOT NULL DEFAULT 0,
                           notes         TEXT,
                           created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           created_by    BIGINT,
                           updated_by    BIGINT
);
CREATE INDEX idx_purchases_branch_id ON purchases(branch_id);
CREATE INDEX idx_purchases_supplier_id ON purchases(supplier_id);

CREATE TABLE purchase_items (
                                id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                purchase_id   BIGINT NOT NULL REFERENCES purchases(id),
                                variant_id    BIGINT NOT NULL REFERENCES product_variants(id),
                                quantity      NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
                                purchase_rate NUMERIC(12, 2) NOT NULL,
                                tax_percent   NUMERIC(5, 2) NOT NULL DEFAULT 0,
                                line_total    NUMERIC(12, 2) NOT NULL,
                                batch_no      VARCHAR(60),
                                expiry_date   DATE
);
CREATE INDEX idx_purchase_items_purchase_id ON purchase_items(purchase_id);

CREATE TABLE supplier_payments (
                                   id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                   supplier_id BIGINT NOT NULL REFERENCES suppliers(id),
                                   purchase_id BIGINT REFERENCES purchases(id),
                                   amount      NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
                                   method      VARCHAR(30) NOT NULL CHECK (method IN ('CASH', 'UPI', 'CARD', 'NETBANKING', 'BANK_TRANSFER')),
                                   paid_on     DATE NOT NULL DEFAULT CURRENT_DATE,
                                   reference   VARCHAR(100),
                                   created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   created_by  BIGINT
);
CREATE INDEX idx_supplier_payments_supplier_id ON supplier_payments(supplier_id);

-- Inventory Engine
CREATE TABLE stock_batches (
                               id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               branch_id        BIGINT NOT NULL REFERENCES branches(id),
                               variant_id       BIGINT NOT NULL REFERENCES product_variants(id),
                               batch_no         VARCHAR(60) NOT NULL,
                               received_on      DATE NOT NULL DEFAULT CURRENT_DATE,
                               expiry_date      DATE,
                               qty_received     NUMERIC(12, 3) NOT NULL CHECK (qty_received > 0),
                               qty_remaining    NUMERIC(12, 3) NOT NULL CHECK (qty_remaining >= 0),
                               purchase_item_id BIGINT REFERENCES purchase_items(id),
                               created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               created_by       BIGINT
);
CREATE INDEX idx_stock_batches_fefo ON stock_batches(branch_id, variant_id, expiry_date ASC);

CREATE TABLE stock_balances (
                                id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                branch_id      BIGINT NOT NULL REFERENCES branches(id),
                                variant_id     BIGINT NOT NULL REFERENCES product_variants(id),
                                available_qty  NUMERIC(12, 3) NOT NULL DEFAULT 0,
                                reserved_qty   NUMERIC(12, 3) NOT NULL DEFAULT 0,
                                dispatched_qty NUMERIC(12, 3) NOT NULL DEFAULT 0,
                                version        BIGINT NOT NULL DEFAULT 0,
                                created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                created_by     BIGINT,
                                updated_by     BIGINT,
                                UNIQUE (branch_id, variant_id)
);

-- Append-only stock ledger (never update or delete rows)
CREATE TABLE inventory_transactions (
                                        id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                        branch_id      BIGINT NOT NULL REFERENCES branches(id),
                                        variant_id     BIGINT NOT NULL REFERENCES product_variants(id),
                                        batch_id       BIGINT REFERENCES stock_batches(id),
                                        txn_type       VARCHAR(30) NOT NULL CHECK (txn_type IN (
                                                                                                'OPENING', 'PURCHASE_RECEIPT', 'RESERVE', 'RELEASE',
                                                                                                'DISPATCH', 'DELIVERY_RETURN', 'WASTAGE',
                                                                                                'ADJUSTMENT_IN', 'ADJUSTMENT_OUT', 'TRANSFER_IN', 'TRANSFER_OUT')),
                                        quantity       NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
                                        reference_type VARCHAR(40),
                                        reference_id   BIGINT,
                                        reason         TEXT,
                                        created_by     BIGINT,
                                        created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_inv_txn_branch_variant ON inventory_transactions(branch_id, variant_id, created_at DESC);

CREATE TABLE stock_reservations (
                                    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                    order_item_id BIGINT NOT NULL,
                                    branch_id     BIGINT NOT NULL REFERENCES branches(id),
                                    variant_id    BIGINT NOT NULL REFERENCES product_variants(id),
                                    batch_id      BIGINT REFERENCES stock_batches(id),
                                    quantity      NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
                                    status        VARCHAR(30) NOT NULL DEFAULT 'RESERVED' CHECK (status IN ('RESERVED', 'RELEASED', 'DISPATCHED')),
                                    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                    released_at   TIMESTAMPTZ
);
CREATE INDEX idx_stock_res_order_item ON stock_reservations(order_item_id);