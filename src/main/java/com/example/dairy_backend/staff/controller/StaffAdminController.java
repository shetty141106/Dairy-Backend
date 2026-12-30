package com.example.dairy_backend.staff.controller;

import com.example.dairy_backend.common.dto.PageResponse;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.staff.dto.StaffDtos.*;
import com.example.dairy_backend.staff.service.StaffService;
import com.example.dairy_backend.user.entity.UserStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/staff")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class StaffAdminController {

    private final StaffService staffService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@Valid @RequestBody CreateStaffRequest request,
                                @AuthenticationPrincipal CurrentUser actor) {
        return staffService.create(request, actor);
    }

    @GetMapping
    public PageResponse<StaffResponse> list(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal CurrentUser actor) {
        return staffService.list(branchId, status, role, search, pageable, actor);
    }

    @GetMapping("/{id}")
    public StaffResponse get(@PathVariable Long id, @AuthenticationPrincipal CurrentUser actor) {
        return staffService.get(id, actor);
    }

    @PutMapping("/{id}")
    public StaffResponse update(@PathVariable Long id,
                                @Valid @RequestBody UpdateStaffRequest request,
                                @AuthenticationPrincipal CurrentUser actor) {
        return staffService.update(id, request, actor);
    }

    @PatchMapping("/{id}/status")
    public StaffResponse updateStatus(@PathVariable Long id,
                                      @Valid @RequestBody StaffStatusRequest request,
                                      @AuthenticationPrincipal CurrentUser actor) {
        return staffService.updateStatus(id, request.status(), actor);
    }

    @PutMapping("/{id}/branch")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public StaffResponse changeBranch(@PathVariable Long id,
                                      @Valid @RequestBody StaffBranchRequest request,
                                      @AuthenticationPrincipal CurrentUser actor) {
        return staffService.changeBranch(id, request.branchId(), actor);
    }

    @PutMapping("/{id}/roles")
    public StaffResponse updateRoles(@PathVariable Long id,
                                     @Valid @RequestBody StaffRolesRequest request,
                                     @AuthenticationPrincipal CurrentUser actor) {
        return staffService.updateRoles(id, request.roleCodes(), actor);
    }
}
