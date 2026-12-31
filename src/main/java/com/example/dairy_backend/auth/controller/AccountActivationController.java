package com.example.dairy_backend.auth.controller;

import com.example.dairy_backend.auth.dto.ActivationDtos.*;
import com.example.dairy_backend.auth.dto.AuthDtos.OtpSendRequest;
import com.example.dairy_backend.auth.service.AccountActivationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/activation")
@RequiredArgsConstructor
public class AccountActivationController {

    private final AccountActivationService activationService;

    @PostMapping("/request-otp")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestOtp(@Valid @RequestBody OtpSendRequest request) {
        activationService.requestDeliveryPartnerActivationOtp(request.phone());
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody VerifyActivationOtpRequest request) {
        var activation = activationService.verifyOtp(request.phone(), request.otp());
        return activation == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(activation);
    }

    @PostMapping("/set-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPassword(@Valid @RequestBody SetActivationPasswordRequest request) {
        activationService.setPassword(request.activationToken(), request.password());
    }
}
