package com.example.dairy_backend.order.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.order.dto.OrderDtos.*;
import com.example.dairy_backend.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
@RequiredArgsConstructor
public class OrderAdminController {

    private final OrderService orderService;

    @GetMapping
    public List<OrderResponse> list(@RequestParam(required = false) Long branchId,
                                    @AuthenticationPrincipal CurrentUser user) {
        return orderService.listAdminOrders(branchId, user);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody AdminCreateOrderRequest req,
                                @AuthenticationPrincipal CurrentUser user) {
        return orderService.createAdminOrder(req, user.userId(), user);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return orderService.getAdminOrder(id, user);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse cancel(@PathVariable Long id,
                                @RequestBody(required = false) CancelOrderRequest req,
                                @AuthenticationPrincipal CurrentUser user) {
        String reason = req != null ? req.reason() : "Cancelled by admin";
        return orderService.cancelAdminOrder(id, reason, user.userId(), user);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse changeStatus(@PathVariable Long id,
                                      @Valid @RequestBody StatusChangeRequest req,
                                      @AuthenticationPrincipal CurrentUser user) {
        return orderService.changeAdminOrderStatus(id, req.status(), req.reason(), user.userId(), user);
    }

    @GetMapping("/{id}/history")
    public List<OrderHistoryResponse> history(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return orderService.getAdminOrderHistory(id, user);
    }
}