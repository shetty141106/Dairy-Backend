CREATE TABLE delivery_runs (
                               id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               run_no              VARCHAR(40) NOT NULL UNIQUE,
                               branch_id           BIGINT NOT NULL REFERENCES branches(id),
                               delivery_area_id    BIGINT NOT NULL REFERENCES delivery_areas(id),
                               delivery_date       DATE NOT NULL,
                               slot_id             BIGINT NOT NULL REFERENCES delivery_slots(id),
                               delivery_partner_id BIGINT REFERENCES users(id),
                               status              VARCHAR(30) NOT NULL DEFAULT 'PLANNED' CHECK (status IN (
                                                                                                            'PLANNED', 'ASSIGNED', 'LOADED', 'IN_PROGRESS', 'COMPLETED', 'CLOSED')),
                               started_at          TIMESTAMPTZ,
                               completed_at        TIMESTAMPTZ,
                               closed_at           TIMESTAMPTZ,
                               cash_expected       NUMERIC(12, 2) NOT NULL DEFAULT 0,
                               cash_deposited      NUMERIC(12, 2) NOT NULL DEFAULT 0,
                               created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               created_by          BIGINT,
                               updated_by          BIGINT
);
CREATE INDEX idx_delivery_runs_branch_date ON delivery_runs(branch_id, delivery_date);
CREATE INDEX idx_delivery_runs_partner ON delivery_runs(delivery_partner_id, delivery_date);

CREATE TABLE delivery_stops (
                                id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                run_id            BIGINT NOT NULL REFERENCES delivery_runs(id),
                                order_id          BIGINT NOT NULL UNIQUE REFERENCES orders(id),
                                sequence_no       INT NOT NULL DEFAULT 1,
                                status            VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN (
                                                                                                             'SCHEDULED', 'ASSIGNED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED')),
                                eta               TIMESTAMPTZ,
                                arrived_at        TIMESTAMPTZ,
                                delivered_at      TIMESTAMPTZ,
                                failure_reason_id BIGINT REFERENCES failure_reasons(id),
                                failure_note      TEXT,
                                proof_type        VARCHAR(30) NOT NULL DEFAULT 'OTP' CHECK (proof_type IN (
                                                                                                           'OTP', 'PHOTO', 'SIGNATURE', 'NONE')),
                                otp_hash          VARCHAR(255),
                                otp_expires_at    TIMESTAMPTZ,
                                otp_attempts      INT NOT NULL DEFAULT 0,
                                delivery_lat      NUMERIC(10, 7),
                                delivery_lng      NUMERIC(10, 7),
                                created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                created_by        BIGINT,
                                updated_by        BIGINT
);
CREATE INDEX idx_delivery_stops_run_id ON delivery_stops(run_id, sequence_no);

CREATE TABLE delivery_proofs (
                                 id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                 stop_id      BIGINT NOT NULL REFERENCES delivery_stops(id),
                                 proof_type   VARCHAR(30) NOT NULL CHECK (proof_type IN ('OTP', 'PHOTO', 'SIGNATURE')),
                                 file_url     TEXT NOT NULL,
                                 captured_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                 captured_lat NUMERIC(10, 7),
                                 captured_lng NUMERIC(10, 7)
);
CREATE INDEX idx_delivery_proofs_stop_id ON delivery_proofs(stop_id);