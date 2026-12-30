package com.example.dairy_backend.report.dto;

import com.example.dairy_backend.inventory.dto.InventoryDtos.StockBalanceResponse;
import com.example.dairy_backend.inventory.dto.InventoryDtos.StockBatchResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ReportDtos {
    private ReportDtos() {}

    public record DashboardSummaryResponse(
            LocalDate date,
            BigDecimal todaySales,
            long totalTodayOrders,
            Map<String, Long> ordersByStatus,
            long activeSubscriptions,
            long deliveriesDone,
            long deliveriesPending
    ) {}

    public record ShortageOrderAlert(
            Long orderId,
            String orderNo,
            LocalDate deliveryDate,
            Long branchId
    ) {}

    public record FailedDeliveryAlert(
            Long stopId,
            Long orderId,
            String orderNo,
            Long failureReasonId,
            String failureNote
    ) {}

    public record DashboardAlertsResponse(
            List<StockBalanceResponse> lowStock,
            List<StockBatchResponse> expiringBatches,
            List<ShortageOrderAlert> stockShortageOrders,
            List<FailedDeliveryAlert> failedDeliveries
    ) {}
}