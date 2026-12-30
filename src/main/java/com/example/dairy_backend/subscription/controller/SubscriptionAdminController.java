package com.example.dairy_backend.subscription.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.subscription.dto.SubscriptionDtos.*;
import com.example.dairy_backend.subscription.service.SubscriptionOrderGenerator;
import com.example.dairy_backend.subscription.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/subscriptions")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class SubscriptionAdminController {

    private final SubscriptionService subService;
    private final SubscriptionOrderGenerator generator;
    private final BranchAccessService branchAccessService;

    @GetMapping
    public List<SubscriptionResponse> list(@RequestParam(required = false) Long branchId,
                                         @AuthenticationPrincipal CurrentUser user) {
        Long scopedBranchId = branchAccessService.resolveBranchId(user, branchId);
        return scopedBranchId == null ? subService.listAll() : subService.listAllByBranch(scopedBranchId);
    }

    @PostMapping("/generate-orders")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public JobRunResponse generateOrders(@Valid @RequestBody GenerateOrdersRequest req,
                                         @AuthenticationPrincipal CurrentUser user) {
        return generator.generateForDate(req.targetDate(), user.userId());
    }

    @GetMapping("/job-runs")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public List<JobRunResponse> jobRuns() {
        return subService.listJobRuns();
    }
}