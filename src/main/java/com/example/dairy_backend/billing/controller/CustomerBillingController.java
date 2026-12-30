package com.example.dairy_backend.billing.controller;

import com.example.dairy_backend.billing.dto.BillingDtos.*;
import com.example.dairy_backend.billing.service.LedgerService;
import com.example.dairy_backend.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/customer")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerBillingController {

    private final LedgerService ledgerService;

    @GetMapping("/wallet")
    public WalletSummaryResponse wallet(@AuthenticationPrincipal CurrentUser user) {
        return ledgerService.getWalletSummary(user.userId());
    }

    @GetMapping("/transactions")
    public List<LedgerEntryResponse> transactions(@AuthenticationPrincipal CurrentUser user) {
        return ledgerService.getLedger(user.userId());
    }

    @GetMapping("/invoices")
    public List<InvoiceResponse> invoices(@AuthenticationPrincipal CurrentUser user) {
        return ledgerService.getInvoices(user.userId());
    }
}