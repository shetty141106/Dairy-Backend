package com.example.dairy_backend.auth.controller;

import com.example.dairy_backend.auth.dto.AuthDtos.*;
import com.example.dairy_backend.auth.service.AuthService;
import com.example.dairy_backend.common.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/customer/otp/request")
    public OtpSendResponse requestOtp(@Valid @RequestBody OtpSendRequest request, HttpServletRequest http) {
        return authService.requestCustomerOtp(request, http.getRemoteAddr());
    }

    @PostMapping("/customer/otp/verify")
    public AuthResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        return authService.verifyCustomerOtp(request);
    }

    @PostMapping("/delivery/otp/request")
    public OtpSendResponse requestDeliveryOtp(@Valid @RequestBody OtpSendRequest request,
                                               HttpServletRequest http) {
        return authService.requestDeliveryPartnerOtp(request, http.getRemoteAddr());
    }

    @PostMapping("/delivery/otp/verify")
    public AuthResponse verifyDeliveryOtp(@Valid @RequestBody OtpVerifyRequest request) {
        return authService.verifyDeliveryPartnerOtp(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
    }

    @GetMapping("/me")
    public UserSummary me(@AuthenticationPrincipal CurrentUser currentUser) {
        return authService.getCurrentUser(currentUser.userId());
    }
}
