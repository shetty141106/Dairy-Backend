package com.example.dairy_backend.staff.repository;

import com.example.dairy_backend.staff.entity.StaffProfile;
import com.example.dairy_backend.user.entity.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StaffProfileRepository extends JpaRepository<StaffProfile, Long> {

    @Query("""
            select distinct sp
            from StaffProfile sp
            join sp.user u
            left join sp.branch b
            where (:branchId is null or b.id = :branchId)
              and (:status is null or u.status = :status)
              and (:roleCode is null or exists (
                    select r.id from User u2 join u2.roles r
                    where u2.id = u.id and r.code = :roleCode
              ))
              and (:searchPattern = ''
                   or lower(u.fullName) like :searchPattern
                   or lower(u.phone) like :searchPattern
                   or lower(coalesce(u.email, '')) like :searchPattern)
            """)
    Page<StaffProfile> search(@Param("branchId") Long branchId,
                              @Param("status") UserStatus status,
                              @Param("roleCode") String roleCode,
                              @Param("searchPattern") String searchPattern,
                              Pageable pageable);

    Optional<StaffProfile> findByUserId(Long userId);
}
