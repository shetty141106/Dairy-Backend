package com.example.dairy_backend.report.controller;

import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.report.dto.ReportDtos.DashboardAlertsResponse;
import com.example.dairy_backend.report.dto.ReportDtos.DashboardSummaryResponse;
import com.example.dairy_backend.report.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/admin/reports")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final BranchAccessService branchAccessService;

    @GetMapping("/summary")
    public DashboardSummaryResponse summary(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CurrentUser user) {
        Long scopedBranchId = branchAccessService.resolveBranchId(user, branchId);
        return dashboardService.getSummary(scopedBranchId, date);
    }

    @GetMapping("/alerts")
    public DashboardAlertsResponse alerts(
            @RequestParam(required = false) Long branchId,
            @RequestParam(defaultValue = "7") int expiryDays,
            @AuthenticationPrincipal CurrentUser user) {
        if (expiryDays < 1 || expiryDays > 90) {
            throw new IllegalArgumentException("expiryDays must be between 1 and 90");
        }
        Long scopedBranchId = branchAccessService.resolveBranchId(user, branchId);
        return dashboardService.getAlerts(scopedBranchId, expiryDays);
    }
}
