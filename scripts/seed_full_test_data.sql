-- Complete development test-data bootstrap for DairyOS.
-- Run from the repository root with psql. DEVELOPMENT DATABASE ONLY.
-- Existing real users, customer addresses, orders, payments and history are not overwritten.
\set ON_ERROR_STOP on

-- Core catalogue and serviceability fixtures.
\i scripts/seed_sample_catalog.sql
\i scripts/seed_delivery_test_data.sql

-- Bring every active variant at every active branch to at least 100 available units.
-- Only the missing quantity is added, so this script is safe to re-run.
BEGIN;

CREATE TEMP TABLE dairyos_test_stock_seed (
    branch_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    add_qty NUMERIC(12,3) NOT NULL,
    tracks_expiry BOOLEAN NOT NULL,
    batch_id BIGINT
) ON COMMIT DROP;

INSERT INTO dairyos_test_stock_seed (branch_id, variant_id, add_qty, tracks_expiry)
SELECT
    b.id,
    v.id,
    GREATEST(100.000 - COALESCE(sb.available_qty, 0), 0)::NUMERIC(12,3),
    p.tracks_expiry
FROM branches b
CROSS JOIN product_variants v
JOIN products p ON p.id = v.product_id
LEFT JOIN stock_balances sb
    ON sb.branch_id = b.id AND sb.variant_id = v.id
WHERE b.status = 'ACTIVE'
  AND p.status = 'ACTIVE'
  AND v.status = 'ACTIVE'
  AND v.is_available = TRUE;

-- Create expiry batches for the added quantity only.
WITH inserted_batches AS (
    INSERT INTO stock_batches
        (branch_id, variant_id, batch_no, received_on, expiry_date,
         qty_received, qty_remaining, created_at)
    SELECT
        s.branch_id,
        s.variant_id,
        LEFT('TEST-OPENING-' || s.branch_id || '-' || s.variant_id, 60),
        CURRENT_DATE,
        CURRENT_DATE + 180,
        s.add_qty,
        s.add_qty,
        NOW()
    FROM dairyos_test_stock_seed s
    WHERE s.add_qty > 0 AND s.tracks_expiry = TRUE
    RETURNING id, branch_id, variant_id
)
UPDATE dairyos_test_stock_seed s
SET batch_id = b.id
FROM inserted_batches b
WHERE b.branch_id = s.branch_id AND b.variant_id = s.variant_id;

-- Non-expiry-tracked variants receive no batch; all variants receive a stock balance.
INSERT INTO stock_balances
    (branch_id, variant_id, available_qty, reserved_qty, dispatched_qty,
     version, created_at, updated_at)
SELECT branch_id, variant_id, add_qty, 0, 0, 0, NOW(), NOW()
FROM dairyos_test_stock_seed
WHERE add_qty > 0
ON CONFLICT (branch_id, variant_id)
DO UPDATE SET
    available_qty = stock_balances.available_qty + EXCLUDED.available_qty,
    updated_at = NOW();

-- Keep the append-only inventory ledger in sync with each seeded stock increase.
INSERT INTO inventory_transactions
    (branch_id, variant_id, batch_id, txn_type, quantity,
     reference_type, reason, created_at)
SELECT
    branch_id,
    variant_id,
    batch_id,
    'OPENING',
    add_qty,
    'TEST_SEED',
    'Development test fixture: opening stock top-up to 100 available units',
    NOW()
FROM dairyos_test_stock_seed
WHERE add_qty > 0;

COMMIT;

-- Summary: expected active variants show at least 100 available units per active branch.
SELECT
    b.code AS branch_code,
    p.name AS product,
    v.sku,
    sb.available_qty,
    sb.reserved_qty,
    sb.dispatched_qty,
    CASE WHEN sb.available_qty >= 100 THEN 'READY' ELSE 'CHECK' END AS test_stock_status
FROM stock_balances sb
JOIN branches b ON b.id = sb.branch_id
JOIN product_variants v ON v.id = sb.variant_id
JOIN products p ON p.id = v.product_id
WHERE b.status = 'ACTIVE'
  AND p.status = 'ACTIVE'
  AND v.status = 'ACTIVE'
  AND v.is_available = TRUE
ORDER BY b.code, p.name, v.sku;

-- Reminder: create/login a real customer through the app/auth flow, attach it to
-- the same active branch, and save an address using pincode 400001 or 400002.
-- Orders, subscriptions, delivery runs, payments, invoices, attendance and audit
-- events should be created through their application workflows to preserve invariants.
