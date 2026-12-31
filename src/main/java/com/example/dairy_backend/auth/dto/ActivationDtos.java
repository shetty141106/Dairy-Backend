package com.example.dairy_backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ActivationDtos {
    private ActivationDtos() {}

    public record VerifyActivationOtpRequest(
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits")
            String otp
    ) {}

    public record SetActivationPasswordRequest(
            @NotBlank String activationToken,
            @NotBlank @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
            String password
    ) {}

    public record ActivationTokenResponse(String activationToken, long expiresInSeconds) {}
}
