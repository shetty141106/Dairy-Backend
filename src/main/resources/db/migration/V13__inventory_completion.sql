-- Inventory completion: transfers, delivery reconciliation and inspected returns.
CREATE TABLE stock_transfers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transfer_no VARCHAR(40) NOT NULL UNIQUE,
    source_branch_id BIGINT NOT NULL REFERENCES branches(id),
    destination_branch_id BIGINT NOT NULL REFERENCES branches(id),
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED'
        CHECK (status IN ('CREATED','IN_TRANSIT','RECEIVED','CANCELLED')),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by BIGINT,
    updated_by BIGINT,
    CHECK (source_branch_id <> destination_branch_id)
);
CREATE INDEX idx_stock_transfers_source ON stock_transfers(source_branch_id, status);
CREATE INDEX idx_stock_transfers_destination ON stock_transfers(destination_branch_id, status);

CREATE TABLE stock_transfer_items (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transfer_id BIGINT NOT NULL REFERENCES stock_transfers(id),
    variant_id BIGINT NOT NULL REFERENCES product_variants(id),
    source_batch_id BIGINT REFERENCES stock_batches(id),
    batch_no VARCHAR(60),
    expiry_date DATE,
    quantity NUMERIC(12,3) NOT NULL CHECK (quantity > 0)
);
CREATE INDEX idx_stock_transfer_items_transfer ON stock_transfer_items(transfer_id);

CREATE TABLE inventory_returns (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_item_id BIGINT NOT NULL UNIQUE,
    branch_id BIGINT NOT NULL REFERENCES branches(id),
    variant_id BIGINT NOT NULL REFERENCES product_variants(id),
    returned_qty NUMERIC(12,3) NOT NULL CHECK (returned_qty > 0),
    sellable_qty NUMERIC(12,3) NOT NULL DEFAULT 0 CHECK (sellable_qty >= 0),
    damaged_qty NUMERIC(12,3) NOT NULL DEFAULT 0 CHECK (damaged_qty >= 0),
    expiry_date DATE,
    reason TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by BIGINT,
    CHECK (sellable_qty + damaged_qty = returned_qty)
);

-- The existing ledger vocabulary already covers transfer and return stock movements.
ALTER TABLE inventory_transactions DROP CONSTRAINT IF EXISTS inventory_transactions_txn_type_check;
ALTER TABLE inventory_transactions ADD CONSTRAINT inventory_transactions_txn_type_check
    CHECK (txn_type IN ('OPENING','PURCHASE_RECEIPT','RESERVE','RELEASE','DISPATCH',
        'DELIVERY_RETURN','WASTAGE','ADJUSTMENT_IN','ADJUSTMENT_OUT','TRANSFER_IN','TRANSFER_OUT'));
-- Delivery completion is a state reconciliation, not a second physical stock movement.
-- Reservation states are extended for idempotent delivery/return reconciliation.
ALTER TABLE stock_reservations DROP CONSTRAINT IF EXISTS stock_reservations_status_check;
ALTER TABLE stock_reservations ADD CONSTRAINT stock_reservations_status_check
    CHECK (status IN ('RESERVED','RELEASED','DISPATCHED','DELIVERED','RETURNED'));
