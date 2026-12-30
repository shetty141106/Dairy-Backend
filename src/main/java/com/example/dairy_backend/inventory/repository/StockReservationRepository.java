package com.example.dairy_backend.inventory.repository;

import com.example.dairy_backend.inventory.entity.ReservationStatus;
import com.example.dairy_backend.inventory.entity.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {
    List<StockReservation> findByOrderItemIdAndStatus(Long orderItemId, ReservationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from StockReservation r where r.orderItemId = :orderItemId and r.status = :status order by r.id")
    List<StockReservation> lockByOrderItemIdAndStatus(@Param("orderItemId") Long orderItemId,
                                                       @Param("status") ReservationStatus status);
    List<StockReservation> findByBranchIdAndStatus(Long branchId, ReservationStatus status);
}