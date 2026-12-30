package com.example.dairy_backend.order.repository;

import com.example.dairy_backend.order.entity.Order;
import com.example.dairy_backend.order.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByCustomerUserIdOrderByDeliveryDateDescIdDesc(Long customerId);
    Optional<Order> findByIdAndCustomerUserId(Long id, Long customerId);
    List<Order> findByBranchIdAndDeliveryDateAndSlotIdAndStatus(
            Long branchId, LocalDate deliveryDate, Long slotId, OrderStatus status);
    List<Order> findByBranchIdOrderByDeliveryDateDescIdDesc(Long branchId);
    List<Order> findByDeliveryDate(LocalDate deliveryDate);
    List<Order> findByBranchIdAndDeliveryDate(Long branchId, LocalDate deliveryDate);
    List<Order> findByStockShortageTrueAndStatusIn(List<OrderStatus> statuses);
    List<Order> findByBranchIdAndStockShortageTrueAndStatusIn(Long branchId, List<OrderStatus> statuses);
    Optional<Order> findByIdempotencyKey(String idempotencyKey);
}