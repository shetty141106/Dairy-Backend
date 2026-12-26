CREATE TABLE customers (
                           user_id       BIGINT PRIMARY KEY REFERENCES users(id),
                           customer_code VARCHAR(30) NOT NULL UNIQUE,
                           branch_id     BIGINT NOT NULL REFERENCES branches(id),
                           email         VARCHAR(150),
                           billing_mode  VARCHAR(30) NOT NULL DEFAULT 'POSTPAID' CHECK (billing_mode IN ('PREPAID', 'POSTPAID')),
                           status        VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'BLOCKED')),
                           notes         TEXT,
                           joined_on     DATE NOT NULL DEFAULT CURRENT_DATE,
                           created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           created_by    BIGINT,
                           updated_by    BIGINT
);
CREATE INDEX idx_customers_branch_id ON customers(branch_id);

CREATE TABLE customer_addresses (
                                    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                    customer_id      BIGINT NOT NULL REFERENCES customers(user_id),
                                    label            VARCHAR(40) NOT NULL DEFAULT 'Home',
                                    line1            VARCHAR(200) NOT NULL,
                                    line2            VARCHAR(200),
                                    landmark         VARCHAR(150),
                                    city             VARCHAR(100) NOT NULL,
                                    pincode          VARCHAR(10) NOT NULL,
                                    latitude         NUMERIC(10, 7),
                                    longitude        NUMERIC(10, 7),
                                    delivery_area_id BIGINT REFERENCES delivery_areas(id),
                                    contact_name     VARCHAR(120),
                                    contact_phone    VARCHAR(20),
                                    is_default       BOOLEAN NOT NULL DEFAULT FALSE,
                                    status           VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                                    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                    created_by       BIGINT,
                                    updated_by       BIGINT
);
CREATE INDEX idx_customer_addresses_customer_id ON customer_addresses(customer_id);
CREATE INDEX idx_customer_addresses_pincode ON customer_addresses(pincode);