-- A customer may have only one non-void invoice for an exact billing period.
CREATE UNIQUE INDEX uq_invoices_customer_period_active
    ON invoices(customer_id, period_from, period_to)
    WHERE status <> 'VOID';

-- A branch/area/slot/date combination represents one delivery run.
-- This is a final database guard against concurrent duplicate run generation.
CREATE UNIQUE INDEX uq_delivery_runs_area_slot_date
    ON delivery_runs(delivery_area_id, slot_id, delivery_date);
