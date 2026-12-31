package com.example.dairy_backend.delivery.repository;

import com.example.dairy_backend.delivery.entity.DeliveryPartner;
import com.example.dairy_backend.delivery.entity.DeliveryPartnerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {

    Optional<DeliveryPartner> findByUserId(Long userId);

    @Query("""
            select dp
            from DeliveryPartner dp
            join dp.user u
            join dp.branch b
            where (:branchId is null or b.id = :branchId)
              and (:status is null or dp.status = :status)
              and (:areaId is null or exists (
                   select area.id
                   from DeliveryPartner areaPartner
                   join areaPartner.areas area
                   where areaPartner = dp and area.id = :areaId
              ))
              and (:searchPattern = ''
                   or lower(u.fullName) like :searchPattern
                   or lower(u.phone) like :searchPattern
                   or lower(coalesce(u.email, '')) like :searchPattern
                   or lower(coalesce(dp.vehicleNo, '')) like :searchPattern
                   or lower(coalesce(dp.licenseNo, '')) like :searchPattern)
            """)
    Page<DeliveryPartner> search(@Param("branchId") Long branchId,
                                 @Param("status") DeliveryPartnerStatus status,
                                 @Param("areaId") Long areaId,
                                 @Param("searchPattern") String searchPattern,
                                 Pageable pageable);
}
