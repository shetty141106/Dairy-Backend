package com.example.dairy_backend.purchase.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.purchase.dto.PurchaseDtos.*;
import com.example.dairy_backend.purchase.service.PurchaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('OWNER','ADMIN','BRANCH_MANAGER')")
@RequiredArgsConstructor
public class PurchaseAdminController {
    private final PurchaseService service;
    @GetMapping("/purchases") public List<PurchaseResponse> list(@RequestParam(required=false) Long branchId,
        @AuthenticationPrincipal CurrentUser user) { return service.list(branchId,user); }
    @GetMapping("/purchases/{id}") public PurchaseResponse get(@PathVariable Long id,
        @AuthenticationPrincipal CurrentUser user) { return service.get(id,user); }
    @PostMapping("/purchases") @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse create(@Valid @RequestBody PurchaseRequest req,@AuthenticationPrincipal CurrentUser user) {
        return service.create(req,user);
    }
    @PostMapping("/purchases/{id}/receive") public PurchaseResponse receive(@PathVariable Long id,
        @AuthenticationPrincipal CurrentUser user) { return service.receive(id,user); }
    @PostMapping("/purchases/{id}/cancel") public PurchaseResponse cancel(@PathVariable Long id,
        @AuthenticationPrincipal CurrentUser user) { return service.cancel(id,user); }
    @PostMapping("/supplier-payments") @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierPaymentResponse payment(@Valid @RequestBody SupplierPaymentRequest req,
        @AuthenticationPrincipal CurrentUser user) { return service.recordPayment(req,user); }
    @GetMapping("/suppliers/{supplierId}/payments") @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public List<SupplierPaymentResponse> payments(@PathVariable Long supplierId) { return service.payments(supplierId); }
}