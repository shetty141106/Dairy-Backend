package com.example.dairy_backend.branch.controller;

import com.example.dairy_backend.branch.dto.BranchDtos.*;
import com.example.dairy_backend.branch.service.BranchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
    @PreAuthorize("hasRole('OWNER')")
    public List<BranchResponse> listBranches() {
        return branchService.listBranches();
    }

    @PostMapping("/branches")
    @PreAuthorize("hasRole('OWNER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse createBranch(@Valid @RequestBody BranchRequest req) {
        return branchService.createBranch(req);
    }

    @GetMapping("/branches/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public BranchResponse getBranch(@PathVariable Long id) {
        return branchService.getBranch(id);
    }

    @PutMapping("/branches/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public BranchResponse updateBranch(@PathVariable Long id, @Valid @RequestBody BranchRequest req) {
        return branchService.updateBranch(id, req);
    }

    @PatchMapping("/branches/{id}/status")
    @PreAuthorize("hasRole('OWNER')")
    public BranchResponse updateBranchStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return branchService.updateBranchStatus(id, req.status());
    }

    // Operational settings
    @GetMapping("/settings/operations")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public Map<String, String> getSettings(@RequestParam(required = false) Long branchId) {
        return branchService.getSettings(branchId);
    }

    @PutMapping("/settings/operations")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public Map<String, String> updateSettings(@Valid @RequestBody SettingsUpdateRequest req) {
        return branchService.updateSettings(req);
    }

    // Delivery areas
    @GetMapping("/delivery-areas")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<DeliveryAreaResponse> listAreas(@RequestParam(required = false) Long branchId) {
        return branchService.listAreas(branchId);
    }

    @PostMapping("/delivery-areas")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryAreaResponse createArea(@Valid @RequestBody DeliveryAreaRequest req) {
        return branchService.createArea(req);
    }

    @PutMapping("/delivery-areas/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public DeliveryAreaResponse updateArea(@PathVariable Long id, @Valid @RequestBody DeliveryAreaRequest req) {
        return branchService.updateArea(id, req);
    }

    @DeleteMapping("/delivery-areas/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateArea(@PathVariable Long id) {
        branchService.deactivateArea(id);
    }

    // Delivery slots
    @GetMapping("/delivery-slots")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<DeliverySlotResponse> listSlots(@RequestParam(required = false) Long branchId) {
        return branchService.listSlots(branchId);
    }

    @PostMapping("/delivery-slots")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliverySlotResponse createSlot(@Valid @RequestBody DeliverySlotRequest req) {
        return branchService.createSlot(req);
    }

    @PutMapping("/delivery-slots/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public DeliverySlotResponse updateSlot(@PathVariable Long id, @Valid @RequestBody DeliverySlotRequest req) {
        return branchService.updateSlot(id, req);
    }

    @DeleteMapping("/delivery-slots/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateSlot(@PathVariable Long id) {
        branchService.deactivateSlot(id);
    }

    // Failure reasons
    @GetMapping("/delivery-failure-reasons")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<FailureReasonResponse> listReasons() {
        return branchService.listReasons();
    }

    @PostMapping("/delivery-failure-reasons")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public FailureReasonResponse createReason(@Valid @RequestBody FailureReasonRequest req) {
        return branchService.createReason(req);
    }

    @PutMapping("/delivery-failure-reasons/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public FailureReasonResponse updateReason(@PathVariable Long id, @Valid @RequestBody FailureReasonRequest req) {
        return branchService.updateReason(id, req);
    }
}