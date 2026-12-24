package com.example.dairy_backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Set;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank String identifier,
            @NotBlank String password,
            String clientType,   // "WEB" or "MOBILE" (defaults to WEB)
            String deviceInfo
    ) {}

    public record OtpSendRequest(
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone
    ) {}

    public record OtpVerifyRequest(
            @NotBlank String phone,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must be 6 digits")
            String otp,
            String fullName,
            String deviceInfo
    ) {}

    public record RefreshRequest(
            @NotBlank String refreshToken,
            String clientType
    ) {}

    public record LogoutRequest(
            @NotBlank String refreshToken
    ) {}

    public record UserSummary(
            Long id,
            String fullName,
            String phone,
            String email,
            Set<String> roles,
            Set<String> permissions
    ) {}

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            boolean isNewUser,
            UserSummary user
    ) {}

    public record OtpSendResponse(
            String message,
            long expiresInSeconds
    ) {}
}