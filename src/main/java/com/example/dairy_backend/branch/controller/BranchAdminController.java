package com.example.dairy_backend.branch.controller;

import com.example.dairy_backend.branch.dto.BranchDtos.*;
import com.example.dairy_backend.branch.service.BranchService;
import com.example.dairy_backend.common.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class BranchAdminController {

    private final BranchService branchService;

    // Branches
    @GetMapping("/branches")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<BranchResponse> listBranches(@AuthenticationPrincipal CurrentUser user) {
        return branchService.listBranches(user);
    }

    @PostMapping("/branches")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse createBranch(@Valid @RequestBody BranchRequest req,
                                       @AuthenticationPrincipal CurrentUser user) {
        return branchService.createBranch(req, user);
    }

    @GetMapping("/branches/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public BranchResponse getBranch(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return branchService.getBranch(id, user);
    }

    @PutMapping("/branches/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public BranchResponse updateBranch(@PathVariable Long id, @Valid @RequestBody BranchRequest req,
                                        @AuthenticationPrincipal CurrentUser user) {
        return branchService.updateBranch(id, req, user);
    }

    @PatchMapping("/branches/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public BranchResponse updateBranchStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req,
                                             @AuthenticationPrincipal CurrentUser user) {
        return branchService.updateBranchStatus(id, req.status(), user);
    }

    // Operational settings
    @GetMapping("/settings/operations")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public Map<String, String> getSettings(@RequestParam(required = false) Long branchId,
                                             @AuthenticationPrincipal CurrentUser user) {
        return branchService.getSettings(branchId, user);
    }

    @PutMapping("/settings/operations")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public Map<String, String> updateSettings(@Valid @RequestBody SettingsUpdateRequest req,
                                                @AuthenticationPrincipal CurrentUser user) {
        return branchService.updateSettings(req, user);
    }

    // Delivery areas
    @GetMapping("/delivery-areas")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<DeliveryAreaResponse> listAreas(@RequestParam(required = false) Long branchId,
                                               @AuthenticationPrincipal CurrentUser user) {
        return branchService.listAreas(branchId, user);
    }

    @PostMapping("/delivery-areas")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryAreaResponse createArea(@Valid @RequestBody DeliveryAreaRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return branchService.createArea(req, user);
    }

    @PutMapping("/delivery-areas/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public DeliveryAreaResponse updateArea(@PathVariable Long id, @Valid @RequestBody DeliveryAreaRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return branchService.updateArea(id, req, user);
    }

    @DeleteMapping("/delivery-areas/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateArea(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        branchService.deactivateArea(id, user);
    }

    // Delivery slots
    @GetMapping("/delivery-slots")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<DeliverySlotResponse> listSlots(@RequestParam(required = false) Long branchId,
                                               @AuthenticationPrincipal CurrentUser user) {
        return branchService.listSlots(branchId, user);
    }

    @PostMapping("/delivery-slots")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliverySlotResponse createSlot(@Valid @RequestBody DeliverySlotRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return branchService.createSlot(req, user);
    }

    @PutMapping("/delivery-slots/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public DeliverySlotResponse updateSlot(@PathVariable Long id, @Valid @RequestBody DeliverySlotRequest req,
                                               @AuthenticationPrincipal CurrentUser user) {
        return branchService.updateSlot(id, req, user);
    }

    @DeleteMapping("/delivery-slots/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateSlot(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        branchService.deactivateSlot(id, user);
    }

    // Failure reasons
    @GetMapping("/delivery-failure-reasons")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public List<FailureReasonResponse> listReasons() {
        return branchService.listReasons();
    }

    @PostMapping("/delivery-failure-reasons")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public FailureReasonResponse createReason(@Valid @RequestBody FailureReasonRequest req) {
        return branchService.createReason(req);
    }

    @PutMapping("/delivery-failure-reasons/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public FailureReasonResponse updateReason(@PathVariable Long id, @Valid @RequestBody FailureReasonRequest req) {
        return branchService.updateReason(id, req);
    }
}