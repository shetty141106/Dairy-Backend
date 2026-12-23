CREATE TABLE users (
                       id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       user_type       VARCHAR(30) NOT NULL CHECK (user_type IN ('STAFF', 'DELIVERY', 'CUSTOMER', 'SUPPLIER')),
                       full_name       VARCHAR(150) NOT NULL,
                       phone           VARCHAR(20) NOT NULL UNIQUE,
                       email           VARCHAR(150) UNIQUE,
                       password_hash   VARCHAR(255),
                       status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED')),
                       failed_attempts INT NOT NULL DEFAULT 0,
                       locked_until    TIMESTAMPTZ,
                       last_login_at   TIMESTAMPTZ,
                       created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       created_by      BIGINT,
                       updated_by      BIGINT
);

CREATE TABLE roles (
                       id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       code        VARCHAR(30) NOT NULL UNIQUE,
                       name        VARCHAR(100) NOT NULL,
                       created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE permissions (
                             id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             code        VARCHAR(60) NOT NULL UNIQUE,
                             module      VARCHAR(40) NOT NULL,
                             created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE role_permissions (
                                  role_id       BIGINT NOT NULL REFERENCES roles(id),
                                  permission_id BIGINT NOT NULL REFERENCES permissions(id),
                                  PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE user_roles (
                            user_id BIGINT NOT NULL REFERENCES users(id),
                            role_id BIGINT NOT NULL REFERENCES roles(id),
                            PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_tokens (
                                id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                user_id        BIGINT NOT NULL REFERENCES users(id),
                                token_hash     VARCHAR(255) NOT NULL UNIQUE,
                                family_id      UUID NOT NULL,
                                device_info    VARCHAR(255),
                                expires_at     TIMESTAMPTZ NOT NULL,
                                revoked_at     TIMESTAMPTZ,
                                replaced_by_id BIGINT REFERENCES refresh_tokens(id),
                                created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_family_id ON refresh_tokens(family_id);

CREATE TABLE otp_requests (
                              id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              phone       VARCHAR(20) NOT NULL,
                              purpose     VARCHAR(30) NOT NULL CHECK (purpose IN ('LOGIN', 'RESET')),
                              otp_hash    VARCHAR(255) NOT NULL,
                              expires_at  TIMESTAMPTZ NOT NULL,
                              attempts    INT NOT NULL DEFAULT 0,
                              verified_at TIMESTAMPTZ,
                              ip          VARCHAR(64),
                              created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_otp_requests_phone_purpose ON otp_requests(phone, purpose, created_at DESC);

CREATE TABLE attendance (
                            id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            user_id      BIGINT NOT NULL REFERENCES users(id),
                            work_date    DATE NOT NULL,
                            check_in_at  TIMESTAMPTZ,
                            check_out_at TIMESTAMPTZ,
                            check_in_lat NUMERIC(10, 7),
                            check_in_lng NUMERIC(10, 7),
                            source       VARCHAR(30) NOT NULL CHECK (source IN ('WEB', 'MOBILE')),
                            created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                            updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                            UNIQUE (user_id, work_date)
);

CREATE TABLE audit_logs (
                            id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            actor_user_id BIGINT REFERENCES users(id),
                            action        VARCHAR(60) NOT NULL,
                            entity_type   VARCHAR(60) NOT NULL,
                            entity_id     BIGINT,
                            before_json   JSONB,
                            after_json    JSONB,
                            ip            VARCHAR(64),
                            created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_actor ON audit_logs(actor_user_id, created_at DESC);

CREATE TABLE idempotency_keys (
                                  key             VARCHAR(128) PRIMARY KEY,
                                  user_id         BIGINT REFERENCES users(id),
                                  endpoint        VARCHAR(255) NOT NULL,
                                  request_hash    VARCHAR(255) NOT NULL,
                                  response_status INT NOT NULL,
                                  response_body   JSONB,
                                  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);