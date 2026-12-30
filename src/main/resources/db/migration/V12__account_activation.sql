ALTER TABLE users
    ADD COLUMN activation_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVATED'
    CHECK (activation_status IN ('PENDING', 'ACTIVATED', 'CANCELLED'));

-- Accounts created by the earlier staff/delivery modules were inactive and had no password.
-- Mark those as pending so they can complete the new activation flow.
UPDATE users
SET activation_status = 'PENDING'
WHERE user_type IN ('STAFF', 'DELIVERY')
  AND status = 'INACTIVE'
  AND password_hash IS NULL;

ALTER TABLE otp_requests
    DROP CONSTRAINT otp_requests_purpose_check;

ALTER TABLE otp_requests
    ADD CONSTRAINT otp_requests_purpose_check
    CHECK (purpose IN ('LOGIN', 'RESET', 'ACTIVATION'));

CREATE TABLE account_activation_tokens (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activation_tokens_user_id ON account_activation_tokens(user_id);
CREATE INDEX idx_activation_tokens_expires_at ON account_activation_tokens(expires_at);
