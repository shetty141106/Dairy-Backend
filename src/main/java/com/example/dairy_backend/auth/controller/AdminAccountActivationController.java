package com.example.dairy_backend.auth.controller;

import com.example.dairy_backend.auth.service.AccountActivationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/accounts")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
public class AdminAccountActivationController {

    private final AccountActivationService activationService;

    @PostMapping("/{id}/activation/resend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resendActivation(@PathVariable Long id) {
        activationService.resendActivationOtp(id);
    }
}
