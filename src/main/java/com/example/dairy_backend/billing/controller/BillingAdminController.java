package com.example.dairy_backend.billing.controller;

import com.example.dairy_backend.billing.dto.BillingDtos.*;
import com.example.dairy_backend.billing.service.LedgerService;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.customer.service.CustomerService;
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
    private final BranchAccessService branchAccessService;
    private final CustomerService customerService;

    @GetMapping("/payments")
    public List<PaymentResponse> payments(@RequestParam(required = false) Long customerId,
                                           @RequestParam(required = false) Long branchId,
                                           @AuthenticationPrincipal CurrentUser user) {
        if (customerId != null) {
            assertCustomerAccess(customerId, user);
            return ledgerService.getPayments(customerId);
        }
        Long scopedBranchId = branchAccessService.resolveBranchId(user, branchId);
        return scopedBranchId == null ? ledgerService.getPayments(null)
                : ledgerService.getPaymentsByBranch(scopedBranchId);
    }

    @PostMapping("/payments/manual")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse recordManualPayment(@Valid @RequestBody ManualPaymentRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.recordPaymentForAdmin(req, user.userId(), user);
    }

    @PostMapping("/payments/{id}/refund")
    @PreAuthorize("hasAuthority('REFUND_CREATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public RefundResponse refund(@PathVariable Long id,
                                 @Valid @RequestBody RefundRequest req,
                                 @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.createRefundForAdmin(id, req, user.userId(), user);
    }

    @PostMapping("/ledger/adjustments")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerEntryResponse adjust(@Valid @RequestBody AdjustmentRequest req,
                                      @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.addAdjustmentForAdmin(req, user.userId(), user);
    }

    @GetMapping("/customers/{id}/ledger")
    public List<LedgerEntryResponse> customerLedger(@PathVariable Long id,
                                                  @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return ledgerService.getLedger(id);
    }

    @GetMapping("/customers/{id}/wallet")
    public WalletSummaryResponse customerWallet(@PathVariable Long id,
                                                   @AuthenticationPrincipal CurrentUser user) {
        assertCustomerAccess(id, user);
        return ledgerService.getWalletSummary(id);
    }

    @GetMapping("/invoices")
    public List<InvoiceResponse> invoices(@RequestParam(required = false) Long customerId,
                                           @RequestParam(required = false) Long branchId,
                                           @AuthenticationPrincipal CurrentUser user) {
        if (customerId != null) {
            assertCustomerAccess(customerId, user);
            return ledgerService.getInvoices(customerId);
        }
        Long scopedBranchId = branchAccessService.resolveBranchId(user, branchId);
        return scopedBranchId == null ? ledgerService.getInvoices(null)
                : ledgerService.getInvoicesByBranch(scopedBranchId);
    }

    @PostMapping("/invoices/generate")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse generateInvoice(@Valid @RequestBody GenerateInvoiceRequest req,
                                           @AuthenticationPrincipal CurrentUser user) {
        return ledgerService.generateInvoiceForAdmin(req, user.userId(), user);
    }
    private void assertCustomerAccess(Long customerId, CurrentUser user) {
        branchAccessService.assertCanAccessBranch(
                user, customerService.findCustomer(customerId).getBranch().getId());
    }
}
