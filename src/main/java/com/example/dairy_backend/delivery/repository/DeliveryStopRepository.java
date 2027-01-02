package com.example.dairy_backend.delivery.repository;

import com.example.dairy_backend.delivery.entity.DeliveryStop;
import com.example.dairy_backend.delivery.entity.DeliveryStopStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.List;

public interface DeliveryStopRepository extends JpaRepository<DeliveryStop, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from DeliveryStop s where s.id = :id")
    Optional<DeliveryStop> findForUpdate(@Param("id") Long id);
    boolean existsByOrderId(Long orderId);
    Optional<DeliveryStop> findByOrderId(Long orderId);
    long countByRunIdAndStatusNotIn(Long runId, List<DeliveryStopStatus> statuses);
    List<DeliveryStop> findByStatus(DeliveryStopStatus status);
    List<DeliveryStop> findByStatusAndRunBranchId(DeliveryStopStatus status, Long branchId);
}