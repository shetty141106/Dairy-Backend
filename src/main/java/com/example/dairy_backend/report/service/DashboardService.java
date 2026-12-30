package com.example.dairy_backend.report.service;

import com.example.dairy_backend.delivery.entity.DeliveryStop;
import com.example.dairy_backend.delivery.entity.DeliveryStopStatus;
import com.example.dairy_backend.delivery.repository.DeliveryStopRepository;
import com.example.dairy_backend.inventory.service.InventoryService;
import com.example.dairy_backend.order.entity.Order;
import com.example.dairy_backend.order.entity.OrderStatus;
import com.example.dairy_backend.order.repository.OrderRepository;
import com.example.dairy_backend.report.dto.ReportDtos.*;
import com.example.dairy_backend.subscription.entity.SubscriptionStatus;
import com.example.dairy_backend.subscription.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private final OrderRepository orderRepo;
    private final SubscriptionRepository subRepo;
    private final DeliveryStopRepository stopRepo;
    private final InventoryService inventoryService;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(Long branchId, LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now(BUSINESS_ZONE);

        List<Order> todayOrders = branchId == null
                ? orderRepo.findByDeliveryDate(target)
                : orderRepo.findByBranchIdAndDeliveryDate(branchId, target);

        BigDecimal todaySales = todayOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            long count = todayOrders.stream().filter(o -> o.getStatus() == s).count();
            if (count > 0) {
                byStatus.put(s.name(), count);
            }
        }

        long activeSubs = branchId == null
                ? subRepo.countByStatus(SubscriptionStatus.ACTIVE)
                : subRepo.countByStatusAndCustomerBranchId(SubscriptionStatus.ACTIVE, branchId);

        long done = todayOrders.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
        long pending = todayOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.SCHEDULED
                        || o.getStatus() == OrderStatus.ASSIGNED
                        || o.getStatus() == OrderStatus.OUT_FOR_DELIVERY)
                .count();

        return new DashboardSummaryResponse(
                target, todaySales, todayOrders.size(), byStatus, activeSubs, done, pending
        );
    }

    @Transactional(readOnly = true)
    public DashboardAlertsResponse getAlerts(Long branchId, int expiryDays) {
        var lowStock = inventoryService.listLowStock(branchId);
        var expiring = branchId != null
                ? inventoryService.listExpiringBatches(branchId, expiryDays)
                : List.<com.example.dairy_backend.inventory.dto.InventoryDtos.StockBatchResponse>of();

        List<OrderStatus> shortageStatuses = List.of(OrderStatus.SCHEDULED, OrderStatus.ASSIGNED);
        List<Order> shortageOrders = branchId == null
                ? orderRepo.findByStockShortageTrueAndStatusIn(shortageStatuses)
                : orderRepo.findByBranchIdAndStockShortageTrueAndStatusIn(branchId, shortageStatuses);
        List<ShortageOrderAlert> shortages = shortageOrders.stream()
                .map(o -> new ShortageOrderAlert(o.getId(), o.getOrderNo(), o.getDeliveryDate(), o.getBranch().getId()))
                .toList();

        List<DeliveryStop> failedStops = branchId == null
                ? stopRepo.findByStatus(DeliveryStopStatus.FAILED)
                : stopRepo.findByStatusAndRunBranchId(DeliveryStopStatus.FAILED, branchId);
        List<FailedDeliveryAlert> failed = failedStops.stream().map(this::toFailedAlert).toList();

        return new DashboardAlertsResponse(lowStock, expiring, shortages, failed);
    }

    private FailedDeliveryAlert toFailedAlert(DeliveryStop s) {
        return new FailedDeliveryAlert(
                s.getId(),
                s.getOrder().getId(),
                s.getOrder().getOrderNo(),
                s.getFailureReason() != null ? s.getFailureReason().getId() : null,
                s.getFailureNote()
        );
    }
}