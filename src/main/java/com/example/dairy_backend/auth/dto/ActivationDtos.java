package com.example.dairy_backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public final class ActivationDtos {
    private ActivationDtos() {}

    public record VerifyActivationOtpRequest(
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits")
            String otp
    ) {}

}
