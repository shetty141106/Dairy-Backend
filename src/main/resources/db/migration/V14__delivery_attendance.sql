CREATE TABLE delivery_partner_attendance (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    partner_id BIGINT NOT NULL REFERENCES users(id),
    branch_id BIGINT NOT NULL REFERENCES branches(id),
    attendance_date DATE NOT NULL,
    check_in_at TIMESTAMPTZ NOT NULL,
    check_out_at TIMESTAMPTZ,
    check_in_lat NUMERIC(10,7),
    check_in_lng NUMERIC(10,7),
    check_out_lat NUMERIC(10,7),
    check_out_lng NUMERIC(10,7),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_delivery_attendance_partner_date UNIQUE (partner_id, attendance_date),
    CONSTRAINT chk_delivery_attendance_checkout CHECK (check_out_at IS NULL OR check_out_at >= check_in_at)
);
CREATE INDEX idx_delivery_attendance_branch_date ON delivery_partner_attendance(branch_id, attendance_date);