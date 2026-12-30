package com.example.dairy_backend.delivery.controller;

import com.example.dairy_backend.common.dto.PageResponse;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.delivery.dto.DeliveryPartnerDtos.*;
import com.example.dairy_backend.delivery.entity.DeliveryPartnerStatus;
import com.example.dairy_backend.delivery.service.DeliveryPartnerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/delivery-partners")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class DeliveryPartnerAdminController {

    private final DeliveryPartnerService deliveryPartnerService;

    @PostMapping
    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    public DeliveryPartnerResponse create(@Valid @RequestBody CreateDeliveryPartnerRequest request,
                                          @AuthenticationPrincipal CurrentUser actor) {
        return deliveryPartnerService.create(request, actor);
    }

    @GetMapping
    public PageResponse<DeliveryPartnerResponse> list(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) DeliveryPartnerStatus status,
            @RequestParam(required = false) Long areaId,
            @RequestParam(required = false) String search,
            Pageable pageable,
            @AuthenticationPrincipal CurrentUser actor) {
        return deliveryPartnerService.list(branchId, status, areaId, search, pageable, actor);
    }

    @GetMapping("/{id}")
    public DeliveryPartnerResponse get(@PathVariable Long id,
                                       @AuthenticationPrincipal CurrentUser actor) {
        return deliveryPartnerService.get(id, actor);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    public DeliveryPartnerResponse update(@PathVariable Long id,
                                          @Valid @RequestBody UpdateDeliveryPartnerRequest request,
                                          @AuthenticationPrincipal CurrentUser actor) {
        return deliveryPartnerService.update(id, request, actor);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    public DeliveryPartnerResponse updateStatus(@PathVariable Long id,
                                                @Valid @RequestBody DeliveryPartnerStatusRequest request,
                                                @AuthenticationPrincipal CurrentUser actor) {
        return deliveryPartnerService.updateStatus(id, request.status(), actor);
    }

    @PutMapping("/{id}/branch")
    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    public DeliveryPartnerResponse changeBranch(@PathVariable Long id,
                                                 @Valid @RequestBody DeliveryPartnerBranchRequest request,
                                                 @AuthenticationPrincipal CurrentUser actor) {
        return deliveryPartnerService.changeBranch(id, request.branchId(), actor);
    }

    @PutMapping("/{id}/areas")
    @PreAuthorize("hasAuthority('DELIVERY_MANAGE')")
    public DeliveryPartnerResponse updateAreas(@PathVariable Long id,
                                               @Valid @RequestBody DeliveryPartnerAreasRequest request,
                                               @AuthenticationPrincipal CurrentUser actor) {
        return deliveryPartnerService.updateAreas(id, request.areaIds(), actor);
    }
}
