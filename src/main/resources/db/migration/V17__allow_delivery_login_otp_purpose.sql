-- Keep the database OTP-purpose constraint aligned with the OtpPurpose enum.
-- DELIVERY_LOGIN is used by the delivery partner mobile OTP sign-in flow.
ALTER TABLE otp_requests
    DROP CONSTRAINT otp_requests_purpose_check;

ALTER TABLE otp_requests
    ADD CONSTRAINT otp_requests_purpose_check
    CHECK (purpose IN ('LOGIN', 'DELIVERY_LOGIN', 'RESET', 'ACTIVATION'));
