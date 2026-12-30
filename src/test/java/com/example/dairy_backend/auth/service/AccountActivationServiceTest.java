package com.example.dairy_backend.auth.service;

import com.example.dairy_backend.auth.entity.AccountActivationToken;
import com.example.dairy_backend.auth.entity.OtpPurpose;
import com.example.dairy_backend.auth.entity.OtpRequest;
import com.example.dairy_backend.auth.repository.AccountActivationTokenRepository;
import com.example.dairy_backend.auth.repository.OtpRequestRepository;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserActivationStatus;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccountActivationServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final OtpRequestRepository otps = mock(OtpRequestRepository.class);
    private final AccountActivationTokenRepository tokens = mock(AccountActivationTokenRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AccountActivationService service =
            new AccountActivationService(users, otps, tokens, encoder);

    @Test
    void wrongOtpIncrementsAttemptCount() {
        User user = pendingStaff();
        OtpRequest otp = new OtpRequest();
        otp.setPhone(user.getPhone());
        otp.setPurpose(OtpPurpose.ACTIVATION);
        otp.setOtpHash("not-the-hash");
        otp.setExpiresAt(Instant.now().plusSeconds(300));

        when(users.findByPhone(user.getPhone())).thenReturn(Optional.of(user));
        when(otps.findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
                user.getPhone(), OtpPurpose.ACTIVATION)).thenReturn(Optional.of(otp));

        assertThrows(BusinessException.class, () -> service.verifyOtp(user.getPhone(), "123456"));
        assertEquals(1, otp.getAttempts());
        verify(otps).save(otp);
        verify(tokens, never()).save(any());
    }

    @Test
    void rejectsAccountThatWasAlreadyActivatedOrDeactivated() {
        User user = pendingStaff();
        user.setActivationStatus(UserActivationStatus.CANCELLED);
        when(users.findByPhone(user.getPhone())).thenReturn(Optional.of(user));

        assertThrows(BusinessException.class, () -> service.verifyOtp(user.getPhone(), "123456"));
        verify(otps, never()).findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
                any(), any());
    }

    @Test
    void successfulPasswordSetupActivatesAccountAndConsumesToken() {
        User user = pendingStaff();
        AccountActivationToken token = new AccountActivationToken();
        token.setUser(user);
        token.setTokenHash("hashed-token");
        token.setExpiresAt(Instant.now().plusSeconds(600));

        when(tokens.findByTokenHash(any())).thenReturn(Optional.of(token));
        when(encoder.encode("StrongPass123")).thenReturn("bcrypt-hash");

        service.setPassword("raw-activation-token", "StrongPass123");

        assertEquals("bcrypt-hash", user.getPasswordHash());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
        assertEquals(UserActivationStatus.ACTIVATED, user.getActivationStatus());
        assertNotNull(token.getUsedAt());
        verify(users).save(user);
        verify(tokens).save(token);
    }

    private User pendingStaff() {
        User user = new User();
        user.setId(42L);
        user.setUserType(UserType.STAFF);
        user.setPhone("9876543210");
        user.setStatus(UserStatus.INACTIVE);
        user.setActivationStatus(UserActivationStatus.PENDING);
        user.setPasswordHash(null);
        return user;
    }
}
