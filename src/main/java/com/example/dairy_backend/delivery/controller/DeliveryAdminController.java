package com.example.dairy_backend.delivery.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.delivery.dto.DeliveryDtos.*;
import com.example.dairy_backend.delivery.service.DeliveryAllocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/delivery-runs")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class DeliveryAdminController {

    private final DeliveryAllocationService deliveryService;

    @PostMapping("/generate")
    public List<DeliveryRunResponse> generate(@Valid @RequestBody GenerateRunsRequest req,
                                              @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.generateRuns(req, user.userId());
    }

    @GetMapping
    public List<DeliveryRunResponse> list(@RequestParam Long branchId,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return deliveryService.listRuns(branchId, date);
    }

    @GetMapping("/{id}")
    public DeliveryRunResponse get(@PathVariable Long id) {
        return deliveryService.getRun(id);
    }

    @GetMapping("/{id}/pick-list")
    public List<PickListItem> pickList(@PathVariable Long id) {
        return deliveryService.getPickList(id);
    }

    @PutMapping("/{id}/assign")
    public DeliveryRunResponse assign(@PathVariable Long id,
                                      @Valid @RequestBody AssignPartnerRequest req,
                                      @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.assignPartner(id, req.partnerId(), user.userId());
    }

    @PostMapping("/{id}/dispatch")
    public DeliveryRunResponse dispatch(@PathVariable Long id,
                                        @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.dispatchRun(id, user.userId());
    }

    @PostMapping("/{id}/close")
    public DeliveryRunResponse close(@PathVariable Long id,
                                     @Valid @RequestBody CloseRunRequest req) {
        return deliveryService.closeRun(id, req);
    }
}