package com.example.dairy_backend.inventory.controller;

import com.example.dairy_backend.common.security.CurrentUser;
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

    @GetMapping("/stock")
    public List<StockBalanceResponse> listStock(@RequestParam(required = false) Long branchId) {
        return inventoryService.listStock(branchId);
    }

    @GetMapping("/transactions")
    public List<InventoryTxnResponse> listTransactions(@RequestParam Long branchId,
                                                       @RequestParam(required = false) Long variantId) {
        return inventoryService.listTransactions(branchId, variantId);
    }

    @PostMapping("/opening-stock")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public StockBalanceResponse addOpeningStock(@Valid @RequestBody OpeningStockRequest req,
                                                @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.addOpeningStock(req, user.userId());
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public StockBalanceResponse adjustStock(@Valid @RequestBody AdjustmentRequest req,
                                            @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.adjustStock(req, user.userId());
    }

    @PostMapping("/wastage")
    public StockBalanceResponse recordWastage(@Valid @RequestBody WastageRequest req,
                                              @AuthenticationPrincipal CurrentUser user) {
        return inventoryService.recordWastage(req, user.userId());
    }

    @GetMapping("/reservations")
    public List<ReservationResponse> listReservations(@RequestParam Long branchId) {
        return inventoryService.listActiveReservations(branchId);
    }

    @GetMapping("/alerts/low-stock")
    public List<StockBalanceResponse> lowStockAlerts(@RequestParam(required = false) Long branchId) {
        return inventoryService.listLowStock(branchId);
    }

    @GetMapping("/alerts/expiry")
    public List<StockBatchResponse> expiryAlerts(@RequestParam Long branchId,
                                                 @RequestParam(defaultValue = "3") int days) {
        return inventoryService.listExpiringBatches(branchId, days);
    }
}