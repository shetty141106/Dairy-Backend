CREATE TABLE branches (
                          id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          code        VARCHAR(30) NOT NULL UNIQUE,
                          name        VARCHAR(150) NOT NULL,
                          address     TEXT,
                          phone       VARCHAR(20),
                          status      VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                          is_default  BOOLEAN NOT NULL DEFAULT FALSE,
                          created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          created_by  BIGINT,
                          updated_by  BIGINT
);

CREATE TABLE business_settings (
                                   id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                   branch_id     BIGINT REFERENCES branches(id),
                                   setting_key   VARCHAR(80) NOT NULL,
                                   setting_value TEXT NOT NULL,
                                   created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   created_by    BIGINT,
                                   updated_by    BIGINT,
                                   UNIQUE (branch_id, setting_key)
);

CREATE TABLE delivery_areas (
                                id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                branch_id   BIGINT NOT NULL REFERENCES branches(id),
                                name        VARCHAR(120) NOT NULL,
                                pincodes    TEXT[] NOT NULL DEFAULT '{}',
                                status      VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                                created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                created_by  BIGINT,
                                updated_by  BIGINT
);
CREATE INDEX idx_delivery_areas_branch_id ON delivery_areas(branch_id);

CREATE TABLE delivery_slots (
                                id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                branch_id           BIGINT NOT NULL REFERENCES branches(id),
                                name                VARCHAR(80) NOT NULL,
                                start_time          TIME NOT NULL,
                                end_time            TIME NOT NULL,
                                cutoff_time         TIME NOT NULL,
                                cutoff_days_before  INT NOT NULL DEFAULT 1 CHECK (cutoff_days_before IN (0, 1)),
                                status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                                created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                created_by          BIGINT,
                                updated_by          BIGINT
);
CREATE INDEX idx_delivery_slots_branch_id ON delivery_slots(branch_id);

CREATE TABLE failure_reasons (
                                 id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                 code               VARCHAR(40) NOT NULL UNIQUE,
                                 label              VARCHAR(150) NOT NULL,
                                 requires_photo     BOOLEAN NOT NULL DEFAULT FALSE,
                                 reschedule_allowed BOOLEAN NOT NULL DEFAULT TRUE,
                                 status             VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                                 created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                 updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                 created_by         BIGINT,
                                 updated_by         BIGINT
);

CREATE TABLE staff_profiles (
                                user_id     BIGINT PRIMARY KEY REFERENCES users(id),
                                branch_id   BIGINT REFERENCES branches(id),
                                designation VARCHAR(100),
                                joined_on   DATE,
                                notes       TEXT,
                                created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE delivery_partners (
                                   user_id    BIGINT PRIMARY KEY REFERENCES users(id),
                                   branch_id  BIGINT NOT NULL REFERENCES branches(id),
                                   vehicle_no VARCHAR(30),
                                   license_no VARCHAR(50),
                                   status     VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'INACTIVE')),
                                   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE delivery_partner_areas (
                                        partner_id BIGINT NOT NULL REFERENCES delivery_partners(user_id),
                                        area_id    BIGINT NOT NULL REFERENCES delivery_areas(id),
                                        PRIMARY KEY (partner_id, area_id)
);

-- Seed starter defaults
INSERT INTO branches (code, name, status, is_default)
VALUES ('MAIN', 'Main Branch', 'ACTIVE', TRUE)
    ON CONFLICT (code) DO NOTHING;

INSERT INTO business_settings (branch_id, setting_key, setting_value) VALUES
                                                                          (NULL, 'ORDER_CUTOFF_TIME', '22:00'),
                                                                          (NULL, 'SUBSCRIPTION_CUTOFF_TIME', '22:00'),
                                                                          (NULL, 'GENERATION_TIME', '22:30'),
                                                                          (NULL, 'DELIVERY_PROOF_MODE', 'OTP'),
                                                                          (NULL, 'BILLING_MODE', 'BOTH'),
                                                                          (NULL, 'LOW_STOCK_DEFAULT', '10')
    ON CONFLICT DO NOTHING;

INSERT INTO failure_reasons (code, label, requires_photo, reschedule_allowed) VALUES
                                                                                  ('CUSTOMER_UNAVAILABLE', 'Customer not available at home', FALSE, TRUE),
                                                                                  ('ADDRESS_NOT_FOUND', 'Address not found', FALSE, TRUE),
                                                                                  ('REFUSED_DELIVERY', 'Customer refused delivery', FALSE, FALSE),
                                                                                  ('DAMAGED_ITEM', 'Product damaged in transit', TRUE, TRUE)
    ON CONFLICT (code) DO NOTHING;