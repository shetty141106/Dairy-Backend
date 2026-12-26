package com.example.dairy_backend.inventory.repository;

import com.example.dairy_backend.inventory.entity.ReservationStatus;
import com.example.dairy_backend.inventory.entity.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {
    List<StockReservation> findByOrderItemIdAndStatus(Long orderItemId, ReservationStatus status);
    List<StockReservation> findByBranchIdAndStatus(Long branchId, ReservationStatus status);
}