package com.example.dairy_backend.order.service;

import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.order.entity.OrderStatus;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = Map.of(
            OrderStatus.SCHEDULED,        Set.of(OrderStatus.ASSIGNED, OrderStatus.CANCELLED),
            OrderStatus.ASSIGNED,         Set.of(OrderStatus.OUT_FOR_DELIVERY, OrderStatus.CANCELLED),
            OrderStatus.OUT_FOR_DELIVERY, Set.of(OrderStatus.DELIVERED, OrderStatus.FAILED),
            OrderStatus.DELIVERED,        Set.of(OrderStatus.RETURNED),
            OrderStatus.FAILED,           Set.of(OrderStatus.SCHEDULED),
            OrderStatus.CANCELLED,        Set.of(),
            OrderStatus.RETURNED,         Set.of()
    );

    public void validateTransition(OrderStatus from, OrderStatus to) {
        if (from == to) return;
        Set<OrderStatus> allowedNext = ALLOWED.getOrDefault(from, Set.of());
        if (!allowedNext.contains(to)) {
            throw new BusinessException(
                    ErrorCode.INVALID_STATE_TRANSITION,
                    "Cannot move order from " + from + " to " + to
            );
        }
    }
}