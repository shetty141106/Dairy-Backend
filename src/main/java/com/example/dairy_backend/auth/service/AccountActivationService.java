package com.example.dairy_backend.auth.service;

import com.example.dairy_backend.auth.entity.OtpPurpose;
import com.example.dairy_backend.auth.entity.OtpRequest;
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

    private final UserRepository userRepository;
    private final OtpRequestRepository otpRequestRepository;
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
    public void verifyOtp(String phone, String rawOtp) {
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

        user.setStatus(UserStatus.ACTIVE);
        user.setActivationStatus(UserActivationStatus.ACTIVATED);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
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
