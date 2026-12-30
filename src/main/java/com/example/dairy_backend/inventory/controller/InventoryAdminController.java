package com.example.dairy_backend.inventory.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.inventory.dto.InventoryDtos.*;
import com.example.dairy_backend.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class InventoryAdminController {

    private final InventoryService inventoryService;
    private final BranchAccessService branchAccessService;

    @GetMapping("/stock")
    public List<StockBalanceResponse> listStock(@RequestParam(required = false) Long branchId,
                                                @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.listStock(branchAccessService.resolveBranchId(user, branchId));
    }

    @GetMapping("/transactions")
    public List<InventoryTxnResponse> listTransactions(@RequestParam Long branchId,
                                                       @RequestParam(required = false) Long variantId,
                                                       @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.listTransactions(branchAccessService.resolveBranchId(user, branchId), variantId);
    }

    @PostMapping("/opening-stock")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public StockBalanceResponse addOpeningStock(@Valid @RequestBody OpeningStockRequest req,
                                                @AuthenticationPrincipal CurrentUser user) {
        branchAccessService.assertCanAccessBranch(user, req.branchId());
        return inventoryService.addOpeningStock(req, user.userId());
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public StockBalanceResponse adjustStock(@Valid @RequestBody AdjustmentRequest req,
                                            @AuthenticationPrincipal CurrentUser user) {
        branchAccessService.assertCanAccessBranch(user, req.branchId());
        return inventoryService.adjustStock(req, user.userId());
    }

    @PostMapping("/wastage")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public StockBalanceResponse recordWastage(@Valid @RequestBody WastageRequest req,
                                              @AuthenticationPrincipal CurrentUser user) {
        branchAccessService.assertCanAccessBranch(user, req.branchId());
        return inventoryService.recordWastage(req, user.userId());
    }

    @GetMapping("/reservations")
    public List<ReservationResponse> listReservations(@RequestParam Long branchId,
                                                       @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.listActiveReservations(branchAccessService.resolveBranchId(user, branchId));
    }

    @GetMapping("/alerts/low-stock")
    public List<StockBalanceResponse> lowStockAlerts(@RequestParam(required = false) Long branchId,
                                                      @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.listLowStock(branchAccessService.resolveBranchId(user, branchId));
    }

    @GetMapping("/alerts/expiry")
    public List<StockBatchResponse> expiryAlerts(@RequestParam Long branchId,
                                                 @RequestParam(defaultValue = "3") int days,
                                                 @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.listExpiringBatches(branchAccessService.resolveBranchId(user, branchId), days);
    }
}