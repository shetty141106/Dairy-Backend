package com.example.dairy_backend.delivery.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.delivery.dto.DeliveryDtos.*;
import com.example.dairy_backend.delivery.service.DeliveryAllocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/v1/delivery")
@PreAuthorize("hasRole('DELIVERY_PARTNER')")
@RequiredArgsConstructor
public class DeliveryPartnerController {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private final DeliveryAllocationService deliveryService;

    @GetMapping("/failure-reasons")
    public List<FailureReasonOption> failureReasons() {
        return deliveryService.listActiveFailureReasons();
    }

    @GetMapping("/runs/assigned/list")
    public List<DeliveryRunResponse> assignedRuns(@AuthenticationPrincipal CurrentUser user) {
        return deliveryService.listPartnerActiveRuns(user.userId());
    }

    @GetMapping("/runs/today")
    public List<DeliveryRunResponse> todayRuns(@AuthenticationPrincipal CurrentUser user) {
        return deliveryService.listPartnerRuns(user.userId(), LocalDate.now(BUSINESS_ZONE));
    }

    @GetMapping("/runs/history")
    public List<DeliveryRunResponse> history(@AuthenticationPrincipal CurrentUser user) {
        return deliveryService.listPartnerRunHistory(user.userId(), LocalDate.now(BUSINESS_ZONE).plusDays(1));
    }

    @GetMapping("/runs/{id}")
    public DeliveryRunResponse getRun(@PathVariable Long id,
                                       @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.getPartnerRun(id, user.userId());
    }

    @GetMapping("/runs/{id}/pick-list")
    public List<PickListItem> pickList(@PathVariable Long id,
                                        @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.getPartnerPickList(id, user.userId());
    }

    @PostMapping("/runs/{id}/start")
    public DeliveryRunResponse startRun(@PathVariable Long id,
                                        @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.startRun(id, user.userId());
    }

    @PostMapping("/stops/{id}/start")
    public DeliveryStopResponse startStop(@PathVariable Long id,
                                          @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.startStop(id, user.userId());
    }

    @PostMapping("/stops/{id}/collect-cash")
    public com.example.dairy_backend.billing.dto.BillingDtos.PaymentResponse collectCash(
            @PathVariable Long id,
            @Valid @RequestBody CashCollectionRequest req,
            @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.collectCash(id, req, user.userId());
    }

    @PostMapping("/stops/{id}/proof")
    public Long recordProof(@PathVariable Long id,
                            @Valid @RequestBody RecordProofRequest req,
                            @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.recordProof(id, req, user.userId());
    }

    @PostMapping("/stops/{id}/complete")
    public DeliveryStopResponse completeStop(@PathVariable Long id,
                                             @Valid @RequestBody CompleteStopRequest req,
                                             @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.completeStop(id, req, user.userId());
    }

    @PostMapping("/stops/{id}/fail")
    public DeliveryStopResponse failStop(@PathVariable Long id,
                                         @Valid @RequestBody FailStopRequest req,
                                         @AuthenticationPrincipal CurrentUser user) {
        return deliveryService.failStop(id, req, user.userId());
    }
}