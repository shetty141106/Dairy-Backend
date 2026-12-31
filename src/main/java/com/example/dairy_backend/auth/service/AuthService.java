package com.example.dairy_backend.auth.service;

import com.example.dairy_backend.auth.dto.AuthDtos.*;
import com.example.dairy_backend.auth.entity.OtpPurpose;
import com.example.dairy_backend.auth.entity.OtpRequest;
import com.example.dairy_backend.auth.entity.RefreshToken;
import com.example.dairy_backend.auth.repository.OtpRequestRepository;
import com.example.dairy_backend.auth.repository.RefreshTokenRepository;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.security.JwtService;
import com.example.dairy_backend.user.entity.Role;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.RoleRepository;
import com.example.dairy_backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final int MAX_OTP_RESENDS = 3;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OtpRequestRepository otpRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.jwt.refresh-days-web:7}")
    private long refreshDaysWeb;

    @Value("${app.jwt.refresh-days-mobile:30}")
    private long refreshDaysMobile;

    @Transactional
    public AuthResponse login(LoginRequest req) {
        String id = req.identifier().trim();
        User user = userRepository.findByEmailOrPhone(id, id)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials"));

        if (user.getStatus() == UserStatus.INACTIVE || user.getPasswordHash() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
        }
        if (user.getStatus() == UserStatus.LOCKED && user.getLockedUntil() != null
                && user.getLockedUntil().isAfter(Instant.now())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Account locked. Try again later.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= MAX_LOGIN_ATTEMPTS) {
                user.setStatus(UserStatus.LOCKED);
                user.setLockedUntil(Instant.now().plus(LOCK_MINUTES, ChronoUnit.MINUTES));
            }
            userRepository.save(user);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setStatus(UserStatus.ACTIVE);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return issueTokens(user, req.clientType(), req.deviceInfo(), UUID.randomUUID(), false);
    }

    @Transactional
    public OtpSendResponse requestCustomerOtp(OtpSendRequest req, String ip) {
        String phone = req.phone().trim();
        Instant tenMinAgo = Instant.now().minus(10, ChronoUnit.MINUTES);
        long recentCount = otpRequestRepository.countByPhoneAndPurposeAndCreatedAtAfter(
                phone, OtpPurpose.LOGIN, tenMinAgo);
        if (recentCount >= MAX_OTP_RESENDS) {
            throw new BusinessException(ErrorCode.CONFLICT, "Too many OTP requests. Please wait 10 minutes.");
        }

        String rawOtp = String.format("%06d", random.nextInt(1_000_000));
        OtpRequest entity = new OtpRequest();
        entity.setPhone(phone);
        entity.setPurpose(OtpPurpose.LOGIN);
        entity.setOtpHash(sha256(rawOtp));
        entity.setExpiresAt(Instant.now().plus(OTP_EXPIRY_MINUTES, ChronoUnit.MINUTES));
        entity.setIp(ip);
        otpRequestRepository.save(entity);

        // Local mock SMS sender (swap with real SmsSender interface later)
        log.info("[MOCK SMS] Login OTP for {}: {}", phone, rawOtp);
        return new OtpSendResponse("OTP sent successfully", OTP_EXPIRY_MINUTES * 60L);
    }

    @Transactional
    public OtpSendResponse requestDeliveryPartnerOtp(OtpSendRequest req, String ip) {
        String phone = req.phone().trim();
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED,
                        "No active delivery partner account found for this number"));
        ensureDeliveryPartnerCanLogin(user);

        Instant now = Instant.now();
        long recentCount = otpRequestRepository.countByPhoneAndPurposeAndCreatedAtAfter(
                phone, OtpPurpose.DELIVERY_LOGIN, now.minus(10, ChronoUnit.MINUTES));
        if (recentCount >= MAX_OTP_RESENDS) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "Too many OTP requests. Please wait 10 minutes.");
        }

        otpRequestRepository.findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
                phone, OtpPurpose.DELIVERY_LOGIN).ifPresent(previous -> {
            previous.setVerifiedAt(now);
            otpRequestRepository.save(previous);
        });

        String rawOtp = String.format("%06d", random.nextInt(1_000_000));
        OtpRequest otp = new OtpRequest();
        otp.setPhone(phone);
        otp.setPurpose(OtpPurpose.DELIVERY_LOGIN);
        otp.setOtpHash(sha256(rawOtp));
        otp.setExpiresAt(now.plus(OTP_EXPIRY_MINUTES, ChronoUnit.MINUTES));
        otp.setIp(ip);
        otpRequestRepository.save(otp);

        // Development mock sender. Replace with the configured SMS provider before production.
        log.info("[MOCK SMS] Delivery partner login OTP for {}: {}", phone, rawOtp);
        return new OtpSendResponse("OTP sent successfully", OTP_EXPIRY_MINUTES * 60L);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthResponse verifyDeliveryPartnerOtp(OtpVerifyRequest req) {
        String phone = req.phone().trim();
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_OTP));
        ensureDeliveryPartnerCanLogin(user);

        OtpRequest otp = otpRequestRepository
                .findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
                        phone, OtpPurpose.DELIVERY_LOGIN)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_OTP));

        Instant now = Instant.now();
        if (!otp.getExpiresAt().isAfter(now) || otp.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new BusinessException(ErrorCode.INVALID_OTP);
        }
        if (!otp.getOtpHash().equals(sha256(req.otp()))) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRequestRepository.save(otp);
            throw new BusinessException(ErrorCode.INVALID_OTP);
        }

        otp.setVerifiedAt(now);
        otpRequestRepository.save(otp);
        user.setLastLoginAt(now);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user = userRepository.save(user);

        return issueTokens(user, "MOBILE", req.deviceInfo(), UUID.randomUUID(), false);
    }

    private void ensureDeliveryPartnerCanLogin(User user) {
        boolean hasDeliveryRole = user.getRoles().stream()
                .anyMatch(role -> "DELIVERY_PARTNER".equals(role.getCode()));
        if (user.getUserType() != UserType.DELIVERY
                || !hasDeliveryRole
                || user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED,
                    "This account is not an active delivery partner");
        }
    }

    @Transactional
    public AuthResponse verifyCustomerOtp(OtpVerifyRequest req) {
        String phone = req.phone().trim();
        OtpRequest otp = otpRequestRepository
                .findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(phone, OtpPurpose.LOGIN)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_OTP));

        if (otp.getExpiresAt().isBefore(Instant.now()) || otp.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new BusinessException(ErrorCode.INVALID_OTP);
        }

        if (!otp.getOtpHash().equals(sha256(req.otp()))) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRequestRepository.save(otp);
            throw new BusinessException(ErrorCode.INVALID_OTP);
        }

        otp.setVerifiedAt(Instant.now());
        otpRequestRepository.save(otp);

        boolean isNewUser = false;
        User user = userRepository.findByPhone(phone).orElse(null);
        if (user == null) {
            isNewUser = true;
            Role customerRole = roleRepository.findByCode("CUSTOMER")
                    .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "CUSTOMER role missing"));
            user = new User();
            user.setUserType(UserType.CUSTOMER);
            user.setPhone(phone);
            user.setFullName(req.fullName() != null && !req.fullName().isBlank() ? req.fullName().trim() : "Customer");
            user.setStatus(UserStatus.ACTIVE);
            user.getRoles().add(customerRole);
        }
        user.setLastLoginAt(Instant.now());
        user = userRepository.save(user);

        return issueTokens(user, "MOBILE", req.deviceInfo(), UUID.randomUUID(), isNewUser);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest req) {
        String hash = sha256(req.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid refresh token"));

        Instant now = Instant.now();
        // Reuse detection: if an already-revoked token is sent again, revoke the whole family
        if (existing.getRevokedAt() != null) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Session revoked. Please log in again.");
        }
        if (existing.getExpiresAt().isBefore(now)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Refresh token expired");
        }

        User user = existing.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Account is not active");
        }

        AuthResponse response = issueTokens(user, req.clientType(), existing.getDeviceInfo(),
                existing.getFamilyId(), false);

        RefreshToken replacement = refreshTokenRepository.findByTokenHash(sha256(response.refreshToken()))
                .orElseThrow();
        existing.setRevokedAt(now);
        existing.setReplacedById(replacement.getId());
        refreshTokenRepository.save(existing);

        return response;
    }

    @Transactional
    public void logout(LogoutRequest req) {
        refreshTokenRepository.findByTokenHash(sha256(req.refreshToken()))
                .ifPresent(token -> {
                    if (token.getRevokedAt() == null) {
                        token.setRevokedAt(Instant.now());
                        refreshTokenRepository.save(token);
                    }
                });
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "User not found"));
        return toSummary(user);
    }

    private AuthResponse issueTokens(User user, String clientType, String deviceInfo,
                                     UUID familyId, boolean isNewUser) {
        Set<String> roles = user.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        Set<String> permissions = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getCode())
                .collect(Collectors.toSet());

        String accessToken = jwtService.createAccessToken(user.getId(), roles, permissions);

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        long days = "MOBILE".equalsIgnoreCase(clientType) ? refreshDaysMobile : refreshDaysWeb;
        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(sha256(rawRefreshToken));
        rt.setFamilyId(familyId);
        rt.setDeviceInfo(deviceInfo);
        rt.setExpiresAt(Instant.now().plus(days, ChronoUnit.DAYS));
        refreshTokenRepository.save(rt);

        return new AuthResponse(accessToken, rawRefreshToken, isNewUser,
                new UserSummary(user.getId(), user.getFullName(), user.getPhone(), user.getEmail(), roles, permissions));
    }

    private UserSummary toSummary(User user) {
        Set<String> roles = user.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        Set<String> permissions = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getCode())
                .collect(Collectors.toSet());
        return new UserSummary(user.getId(), user.getFullName(), user.getPhone(), user.getEmail(), roles, permissions);
    }

    private String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}