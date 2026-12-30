package com.example.dairy_backend.billing.controller;

import com.example.dairy_backend.billing.dto.BillingDtos.*;
import com.example.dairy_backend.billing.service.LedgerService;
import com.example.dairy_backend.common.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class BillingAdminController {

    private final LedgerService ledgerService;

    @GetMapping("/payments")
    public List<PaymentResponse> payments(@RequestParam(required = false) Long customerId) {
        return ledgerService.getPayments(customerId);
    }

    @PostMapping("/payments/manual")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse recordManualPayment(@Valid @RequestBody ManualPaymentRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.recordPayment(req, user.userId());
    }

    @PostMapping("/payments/{id}/refund")
    @PreAuthorize("hasAuthority('REFUND_CREATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public RefundResponse refund(@PathVariable Long id,
                                 @Valid @RequestBody RefundRequest req,
                                 @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.createRefund(id, req, user.userId());
    }

    @PostMapping("/ledger/adjustments")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerEntryResponse adjust(@Valid @RequestBody AdjustmentRequest req,
                                      @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.addAdjustment(req, user.userId());
    }

    @GetMapping("/customers/{id}/ledger")
    public List<LedgerEntryResponse> customerLedger(@PathVariable Long id) {
        return ledgerService.getLedger(id);
    }

    @GetMapping("/customers/{id}/wallet")
    public WalletSummaryResponse customerWallet(@PathVariable Long id) {
        return ledgerService.getWalletSummary(id);
    }

    @GetMapping("/invoices")
    public List<InvoiceResponse> invoices(@RequestParam(required = false) Long customerId) {
        return ledgerService.getInvoices(customerId);
    }

    @PostMapping("/invoices/generate")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse generateInvoice(@Valid @RequestBody GenerateInvoiceRequest req,
                                           @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.generateInvoice(req, user.userId());
    }
}