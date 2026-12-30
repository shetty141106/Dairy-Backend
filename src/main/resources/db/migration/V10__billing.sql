CREATE TABLE invoices (
                          id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          invoice_no   VARCHAR(40) NOT NULL UNIQUE,
                          customer_id  BIGINT NOT NULL REFERENCES customers(user_id),
                          period_from  DATE NOT NULL,
                          period_to    DATE NOT NULL,
                          subtotal     NUMERIC(12, 2) NOT NULL DEFAULT 0,
                          tax_amount   NUMERIC(12, 2) NOT NULL DEFAULT 0,
                          total_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
                          status       VARCHAR(30) NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('DRAFT', 'ISSUED', 'PAID', 'VOID')),
                          issued_on    DATE NOT NULL DEFAULT CURRENT_DATE,
                          due_date     DATE,
                          pdf_url      TEXT,
                          created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          created_by   BIGINT,
                          updated_by   BIGINT
);
CREATE INDEX idx_invoices_customer_id ON invoices(customer_id);

CREATE TABLE invoice_items (
                               id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               invoice_id  BIGINT NOT NULL REFERENCES invoices(id),
                               order_id    BIGINT REFERENCES orders(id),
                               description VARCHAR(200) NOT NULL,
                               quantity    NUMERIC(12, 3) NOT NULL DEFAULT 1,
                               rate        NUMERIC(12, 2) NOT NULL,
                               tax_amount  NUMERIC(12, 2) NOT NULL DEFAULT 0,
                               line_total  NUMERIC(12, 2) NOT NULL
);
CREATE INDEX idx_invoice_items_invoice_id ON invoice_items(invoice_id);

CREATE TABLE payments (
                          id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          payment_no         VARCHAR(40) NOT NULL UNIQUE,
                          customer_id        BIGINT NOT NULL REFERENCES customers(user_id),
                          order_id           BIGINT REFERENCES orders(id),
                          invoice_id         BIGINT REFERENCES invoices(id),
                          purpose            VARCHAR(30) NOT NULL CHECK (purpose IN ('ORDER', 'WALLET_TOPUP', 'DUES')),
                          method             VARCHAR(30) NOT NULL CHECK (method IN ('CASH', 'UPI', 'CARD', 'NETBANKING', 'BANK_TRANSFER')),
                          channel            VARCHAR(30) NOT NULL CHECK (channel IN ('ONLINE', 'COLLECTED_BY_PARTNER', 'COUNTER')),
                          amount             NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
                          status             VARCHAR(30) NOT NULL DEFAULT 'INITIATED' CHECK (status IN (
                                                                                                        'INITIATED', 'SUCCESS', 'FAILED', 'PARTIALLY_REFUNDED', 'REFUNDED')),
                          gateway            VARCHAR(40),
                          gateway_order_id   VARCHAR(100),
                          gateway_payment_id VARCHAR(100) UNIQUE,
                          collected_by       BIGINT REFERENCES users(id),
                          collected_at       TIMESTAMPTZ,
                          idempotency_key    VARCHAR(128) UNIQUE,
                          created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          created_by         BIGINT,
                          updated_by         BIGINT
);
CREATE INDEX idx_payments_customer_id ON payments(customer_id);

CREATE TABLE refunds (
                         id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         refund_no         VARCHAR(40) NOT NULL UNIQUE,
                         payment_id        BIGINT NOT NULL REFERENCES payments(id),
                         amount            NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
                         reason            TEXT NOT NULL,
                         status            VARCHAR(30) NOT NULL DEFAULT 'SUCCESS' CHECK (status IN ('INITIATED', 'SUCCESS', 'FAILED')),
                         gateway_refund_id VARCHAR(100),
                         created_by        BIGINT,
                         created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refunds_payment_id ON refunds(payment_id);

-- Append-only customer ledger (positive = owes more, negative = paid/credit)
CREATE TABLE customer_ledger_entries (
                                         id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                         customer_id    BIGINT NOT NULL REFERENCES customers(user_id),
                                         entry_type     VARCHAR(30) NOT NULL CHECK (entry_type IN (
                                                                                                   'CHARGE', 'PAYMENT', 'WALLET_TOPUP', 'CREDIT', 'REFUND', 'ADJUSTMENT')),
                                         amount         NUMERIC(12, 2) NOT NULL,
                                         reference_type VARCHAR(40),
                                         reference_id   BIGINT,
                                         description    TEXT,
                                         created_by     BIGINT,
                                         created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_ledger_customer_id ON customer_ledger_entries(customer_id, created_at DESC);