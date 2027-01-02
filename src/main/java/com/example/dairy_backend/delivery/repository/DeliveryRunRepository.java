package com.example.dairy_backend.delivery.repository;

import com.example.dairy_backend.delivery.entity.DeliveryRun;
import com.example.dairy_backend.delivery.entity.DeliveryRunStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface DeliveryRunRepository extends JpaRepository<DeliveryRun, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from DeliveryRun r where r.id = :id")
    Optional<DeliveryRun> findForUpdate(@Param("id") Long id);
    List<DeliveryRun> findByBranchIdAndDeliveryDate(Long branchId, LocalDate deliveryDate);
    List<DeliveryRun> findByDeliveryPartnerIdAndDeliveryDate(Long partnerId, LocalDate deliveryDate);
    List<DeliveryRun> findByDeliveryPartnerIdAndStatusInOrderByDeliveryDateAsc(Long partnerId, Collection<DeliveryRunStatus> statuses);
    List<DeliveryRun> findByDeliveryPartnerIdAndDeliveryDateBeforeOrderByDeliveryDateDesc(Long partnerId, LocalDate beforeDate);
    List<DeliveryRun> findByDeliveryPartnerIdOrderByDeliveryDateDesc(Long partnerId);
    boolean existsByDeliveryPartnerIdAndStatusIn(Long partnerId, Collection<DeliveryRunStatus> statuses);
}
