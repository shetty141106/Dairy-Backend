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
@RequestMapping("/api/v1/customer/orders")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerOrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@AuthenticationPrincipal CurrentUser user,
                                    @RequestHeader("Idempotency-Key") String idempotencyKey,
                                    @Valid @RequestBody PlaceOrderRequest req) {
        return orderService.placeCustomerOrder(user.userId(), req, idempotencyKey);
    }

    @GetMapping
    public List<OrderResponse> myOrders(@AuthenticationPrincipal CurrentUser user) {
        return orderService.listCustomerOrders(user.userId());
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return orderService.getCustomerOrder(user.userId(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancelOrder(@AuthenticationPrincipal CurrentUser user,
                                     @PathVariable Long id,
                                     @RequestBody(required = false) CancelOrderRequest req) {
        String reason = req != null ? req.reason() : "Cancelled by customer";
        return orderService.cancelCustomerOrder(user.userId(), id, reason);
    }
}