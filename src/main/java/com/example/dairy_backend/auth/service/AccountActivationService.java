package com.example.dairy_backend.auth.service;

import com.example.dairy_backend.auth.dto.ActivationDtos.ActivationTokenResponse;
import com.example.dairy_backend.auth.entity.AccountActivationToken;
import com.example.dairy_backend.auth.entity.OtpPurpose;
import com.example.dairy_backend.auth.entity.OtpRequest;
import com.example.dairy_backend.auth.repository.AccountActivationTokenRepository;
import com.example.dairy_backend.auth.repository.OtpRequestRepository;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserActivationStatus;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountActivationService {

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final int MAX_OTP_REQUESTS = 3;
    private static final int ACTIVATION_TOKEN_EXPIRY_MINUTES = 10;

    private final UserRepository userRepository;
    private final OtpRequestRepository otpRequestRepository;
    private final AccountActivationTokenRepository activationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public void requestDeliveryPartnerActivationOtp(String phone) {
        String normalizedPhone = phone.trim();
        User user = userRepository.findByPhone(normalizedPhone)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_OTP,
                        "No pending delivery partner account found for this number"));
        if (user.getUserType() != UserType.DELIVERY) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "This activation flow is only for delivery partner accounts");
        }
        sendActivationOtp(user);
    }

    @Transactional
    public void sendActivationOtp(User user) {
        ensureEligibleForActivation(user);
        String phone = user.getPhone();
        Instant now = Instant.now();
        long recentRequests = otpRequestRepository.countByPhoneAndPurposeAndCreatedAtAfter(
                phone, OtpPurpose.ACTIVATION, now.minus(10, ChronoUnit.MINUTES));
        if (recentRequests >= MAX_OTP_REQUESTS) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "Too many activation OTP requests. Please wait 10 minutes.");
        }

        otpRequestRepository.findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
                phone, OtpPurpose.ACTIVATION).ifPresent(previous -> {
            previous.setVerifiedAt(now);
            otpRequestRepository.save(previous);
        });

        String rawOtp = String.format("%06d", random.nextInt(1_000_000));
        OtpRequest otp = new OtpRequest();
        otp.setPhone(phone);
        otp.setPurpose(OtpPurpose.ACTIVATION);
        otp.setOtpHash(sha256(rawOtp));
        otp.setExpiresAt(now.plus(OTP_EXPIRY_MINUTES, ChronoUnit.MINUTES));
        otpRequestRepository.save(otp);

        // Existing project convention: local mock SMS sender. Replace with a real SMS provider later.
        log.info("[MOCK SMS] Account activation OTP for {}: {}", phone, rawOtp);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public ActivationTokenResponse verifyOtp(String phone, String rawOtp) {
        String normalizedPhone = phone.trim();
        User user = userRepository.findByPhone(normalizedPhone)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_OTP));
        ensureEligibleForActivation(user);

        OtpRequest otp = otpRequestRepository
                .findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
                        normalizedPhone, OtpPurpose.ACTIVATION)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_OTP));

        Instant now = Instant.now();
        if (!otp.getExpiresAt().isAfter(now) || otp.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new BusinessException(ErrorCode.INVALID_OTP);
        }
        if (!otp.getOtpHash().equals(sha256(rawOtp))) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRequestRepository.save(otp);
            throw new BusinessException(ErrorCode.INVALID_OTP);
        }

        otp.setVerifiedAt(now);
        otpRequestRepository.save(otp);

        // Delivery partners use passwordless activation; staff retain the existing password-setup flow.
        if (user.getUserType() == UserType.DELIVERY) {
            user.setStatus(UserStatus.ACTIVE);
            user.setActivationStatus(UserActivationStatus.ACTIVATED);
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
            return null;
        }

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        AccountActivationToken token = new AccountActivationToken();
        token.setUser(user);
        token.setTokenHash(sha256(rawToken));
        token.setExpiresAt(now.plus(ACTIVATION_TOKEN_EXPIRY_MINUTES, ChronoUnit.MINUTES));
        activationTokenRepository.save(token);
        return new ActivationTokenResponse(rawToken, ACTIVATION_TOKEN_EXPIRY_MINUTES * 60L);
    }

    @Transactional
    public void setPassword(String rawToken, String newPassword) {
        AccountActivationToken token = activationTokenRepository.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_OTP, "Invalid activation token"));
        Instant now = Instant.now();
        if (token.getUsedAt() != null || !token.getExpiresAt().isAfter(now)) {
            throw new BusinessException(ErrorCode.INVALID_OTP, "Activation token is invalid or expired");
        }
        User user = token.getUser();
        ensureEligibleForActivation(user);
        if (user.getUserType() != UserType.STAFF) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Delivery partners do not set passwords during activation");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setStatus(UserStatus.ACTIVE);
        user.setActivationStatus(UserActivationStatus.ACTIVATED);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        token.setUsedAt(now);
        activationTokenRepository.save(token);
    }

    @Transactional
    public void resendActivationOtp(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Account not found"));
        ensureEligibleForActivation(user);
        sendActivationOtp(user);
    }

    private void ensureEligibleForActivation(User user) {
        if (user.getUserType() != UserType.STAFF && user.getUserType() != UserType.DELIVERY) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only staff and delivery partner accounts use this activation flow");
        }
        if (user.getActivationStatus() != UserActivationStatus.PENDING
                || user.getStatus() != UserStatus.INACTIVE
                || user.getPasswordHash() != null) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "This account is not eligible for activation");
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
