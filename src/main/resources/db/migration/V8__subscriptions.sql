CREATE TABLE subscriptions (
                               id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               subscription_no     VARCHAR(40) NOT NULL UNIQUE,
                               customer_id         BIGINT NOT NULL REFERENCES customers(user_id),
                               address_id          BIGINT NOT NULL REFERENCES customer_addresses(id),
                               slot_id             BIGINT NOT NULL REFERENCES delivery_slots(id),
                               schedule_type       VARCHAR(30) NOT NULL CHECK (schedule_type IN ('DAILY', 'ALTERNATE_DAYS', 'WEEKDAYS')),
                               weekdays            SMALLINT[] NOT NULL DEFAULT '{}',  -- 1=Mon .. 7=Sun
                               start_date          DATE NOT NULL,
                               end_date            DATE,
                               status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED', 'CANCELLED', 'EXPIRED')),
                               paused_from         DATE,
                               paused_until        DATE,
                               last_generated_date DATE,
                               version             BIGINT NOT NULL DEFAULT 0,
                               created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               created_by          BIGINT,
                               updated_by          BIGINT
);
CREATE INDEX idx_subscriptions_customer_id ON subscriptions(customer_id);
CREATE INDEX idx_subscriptions_status ON subscriptions(status);

-- Link orders.subscription_id now that subscriptions exists
ALTER TABLE orders
    ADD CONSTRAINT fk_orders_subscription
        FOREIGN KEY (subscription_id) REFERENCES subscriptions(id);

CREATE TABLE subscription_items (
                                    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                    subscription_id BIGINT NOT NULL REFERENCES subscriptions(id),
                                    variant_id      BIGINT NOT NULL REFERENCES product_variants(id),
                                    quantity        NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
                                    effective_from  DATE NOT NULL,
                                    effective_to    DATE,
                                    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_sub_items_sub_id ON subscription_items(subscription_id);

CREATE TABLE subscription_skips (
                                    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                    subscription_id BIGINT NOT NULL REFERENCES subscriptions(id),
                                    skip_date       DATE NOT NULL,
                                    reason          TEXT,
                                    created_by      BIGINT,
                                    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                    UNIQUE (subscription_id, skip_date)
);

CREATE TABLE subscription_job_runs (
                                       id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                       job_name        VARCHAR(80) NOT NULL,
                                       target_date     DATE NOT NULL,
                                       started_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                       finished_at     TIMESTAMPTZ,
                                       status          VARCHAR(30) NOT NULL CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED')),
                                       generated_count INT NOT NULL DEFAULT 0,
                                       skipped_count   INT NOT NULL DEFAULT 0,
                                       error_message   TEXT
);

-- Used by ShedLock so two server instances never run the same scheduled job twice
CREATE TABLE shedlock (
                          name       VARCHAR(64) NOT NULL PRIMARY KEY,
                          lock_until TIMESTAMPTZ NOT NULL,
                          locked_at  TIMESTAMPTZ NOT NULL,
                          locked_by  VARCHAR(255) NOT NULL
);