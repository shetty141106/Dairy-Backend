package com.example.dairy_backend.subscription.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.subscription.dto.SubscriptionDtos.*;
import com.example.dairy_backend.subscription.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/customer/subscriptions")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerSubscriptionController {

    private final SubscriptionService subService;

    @GetMapping
    public List<SubscriptionResponse> list(@AuthenticationPrincipal CurrentUser user) {
        return subService.listByCustomer(user.userId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionResponse create(@AuthenticationPrincipal CurrentUser user,
                                       @Valid @RequestBody CreateSubscriptionRequest req) {
        return subService.create(user.userId(), req, user.userId());
    }

    @PostMapping("/{id}/items")
    public SubscriptionResponse changeItem(@AuthenticationPrincipal CurrentUser user,
                                           @PathVariable Long id,
                                           @Valid @RequestBody UpdateSubscriptionItemRequest req) {
        return subService.changeItem(id, user.userId(), req);
    }

    @PostMapping("/{id}/pause")
    public SubscriptionResponse pause(@AuthenticationPrincipal CurrentUser user,
                                      @PathVariable Long id,
                                      @Valid @RequestBody PauseRequest req) {
        return subService.pause(id, user.userId(), req);
    }

    @PostMapping("/{id}/resume")
    public SubscriptionResponse resume(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return subService.resume(id, user.userId());
    }

    @PostMapping("/{id}/skips")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addSkip(@AuthenticationPrincipal CurrentUser user,
                        @PathVariable Long id,
                        @Valid @RequestBody SkipRequest req) {
        subService.addSkip(id, user.userId(), req, user.userId());
    }

    @DeleteMapping("/{id}/skips/{skipDate}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSkip(@AuthenticationPrincipal CurrentUser user,
                           @PathVariable Long id,
                           @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate skipDate) {
        subService.removeSkip(id, user.userId(), skipDate);
    }

    @PostMapping("/{id}/cancel")
    public SubscriptionResponse cancel(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return subService.cancel(id, user.userId());
    }
}