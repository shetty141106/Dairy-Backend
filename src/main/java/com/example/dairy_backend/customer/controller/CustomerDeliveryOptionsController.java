package com.example.dairy_backend.customer.controller;

import com.example.dairy_backend.branch.dto.BranchDtos.DeliveryAreaResponse;
import com.example.dairy_backend.branch.dto.BranchDtos.DeliverySlotResponse;
import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.repository.DeliveryAreaRepository;
import com.example.dairy_backend.branch.repository.DeliverySlotRepository;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.customer.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Read-only delivery configuration exposed only to the authenticated customer.
 * The branch is derived from the customer's own account; clients cannot choose
 * another branch by supplying an arbitrary branchId.
 */
@RestController
@RequestMapping("/api/v1/customer/delivery-options")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerDeliveryOptionsController {

    private final CustomerService customerService;
    private final DeliveryAreaRepository areaRepository;
    private final DeliverySlotRepository slotRepository;

    public record DeliveryOptionsResponse(
            List<DeliveryAreaResponse> areas,
            List<DeliverySlotResponse> slots
    ) {}

    @GetMapping
    public DeliveryOptionsResponse getOptions(@AuthenticationPrincipal CurrentUser user) {
        Long branchId = customerService.findCustomer(user.userId()).getBranch().getId();

        List<DeliveryAreaResponse> areas = areaRepository.findByBranchId(branchId).stream()
                .filter(area -> area.getStatus() == ActiveStatus.ACTIVE)
                .map(area -> new DeliveryAreaResponse(
                        area.getId(), branchId, area.getName(), area.getPincodes(), area.getStatus()))
                .toList();

        List<DeliverySlotResponse> slots = slotRepository.findByBranchId(branchId).stream()
                .filter(slot -> slot.getStatus() == ActiveStatus.ACTIVE)
                .map(slot -> new DeliverySlotResponse(
                        slot.getId(), branchId, slot.getName(), slot.getStartTime(),
                        slot.getEndTime(), slot.getCutoffTime(), slot.getCutoffDaysBefore(), slot.getStatus()))
                .toList();

        return new DeliveryOptionsResponse(areas, slots);
    }
}
