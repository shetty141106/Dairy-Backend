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
            select distinct dp
            from DeliveryPartner dp
            join dp.user u
            join dp.branch b
            left join dp.areas a
            where (:branchId is null or b.id = :branchId)
              and (:status is null or dp.status = :status)
              and (:areaId is null or a.id = :areaId)
              and (:search is null
                   or lower(u.fullName) like lower(concat('%', :search, '%'))
                   or lower(u.phone) like lower(concat('%', :search, '%'))
                   or lower(coalesce(u.email, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(dp.vehicleNo, '')) like lower(concat('%', :search, '%'))
                   or lower(coalesce(dp.licenseNo, '')) like lower(concat('%', :search, '%')))
            """)
    Page<DeliveryPartner> search(@Param("branchId") Long branchId,
                                 @Param("status") DeliveryPartnerStatus status,
                                 @Param("areaId") Long areaId,
                                 @Param("search") String search,
                                 Pageable pageable);
}
