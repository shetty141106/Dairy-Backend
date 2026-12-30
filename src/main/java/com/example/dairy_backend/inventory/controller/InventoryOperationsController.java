package com.example.dairy_backend.inventory.controller;

import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.inventory.dto.InventoryOperationDtos.*;
import com.example.dairy_backend.inventory.service.InventoryOperationsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@PreAuthorize("hasAnyRole('OWNER','ADMIN','BRANCH_MANAGER')")
@RequiredArgsConstructor
public class InventoryOperationsController {
    private final InventoryOperationsService operations;
    private final BranchAccessService branchAccess;

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public TransferResponse createTransfer(@Valid @RequestBody CreateTransferRequest request,
                                           @AuthenticationPrincipal CurrentUser user) {
        branchAccess.assertCanAccessBranch(user, request.sourceBranchId());
        branchAccess.assertCanAccessBranch(user, request.destinationBranchId());
        return operations.createTransfer(request, user.userId());
    }

    @GetMapping("/transfers/{transferId}")
    public TransferResponse getTransfer(@PathVariable Long transferId,
                                        @AuthenticationPrincipal CurrentUser user) {
        TransferResponse transfer = operations.getTransfer(transferId);
        branchAccess.assertCanAccessBranch(user, transfer.sourceBranchId());
        branchAccess.assertCanAccessBranch(user, transfer.destinationBranchId());
        return transfer;
    }

    @PostMapping("/transfers/{transferId}/dispatch")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public TransferResponse dispatchTransfer(@PathVariable Long transferId,
                                             @AuthenticationPrincipal CurrentUser user) {
        TransferResponse transfer = operations.getTransfer(transferId);
        branchAccess.assertCanAccessBranch(user, transfer.sourceBranchId());
        branchAccess.assertCanAccessBranch(user, transfer.destinationBranchId());
        return operations.dispatchTransfer(transferId, user.userId());
    }

    @PostMapping("/transfers/{transferId}/receive")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public TransferResponse receiveTransfer(@PathVariable Long transferId,
                                            @AuthenticationPrincipal CurrentUser user) {
        TransferResponse transfer = operations.getTransfer(transferId);
        branchAccess.assertCanAccessBranch(user, transfer.sourceBranchId());
        branchAccess.assertCanAccessBranch(user, transfer.destinationBranchId());
        return operations.receiveTransfer(transferId, user.userId());
    }

    @PostMapping("/transfers/{transferId}/cancel")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public TransferResponse cancelTransfer(@PathVariable Long transferId,
                                           @AuthenticationPrincipal CurrentUser user) {
        TransferResponse transfer = operations.getTransfer(transferId);
        branchAccess.assertCanAccessBranch(user, transfer.sourceBranchId());
        branchAccess.assertCanAccessBranch(user, transfer.destinationBranchId());
        return operations.cancelTransfer(transferId, user.userId());
    }

    @PostMapping("/delivery/complete")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeDelivery(@Valid @RequestBody DeliveryCompletionRequest request,
                                 @AuthenticationPrincipal CurrentUser user) {
        branchAccess.assertCanAccessBranch(user, request.branchId());
        operations.completeDelivery(request.branchId(), request.orderItemId(), user.userId());
    }

    @PostMapping("/delivery/returns")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse recordReturn(@Valid @RequestBody ReturnRequest request,
                                       @AuthenticationPrincipal CurrentUser user) {
        branchAccess.assertCanAccessBranch(user, request.branchId());
        return operations.recordReturn(request, user.userId());
    }
}