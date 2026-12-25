package com.example.dairy_backend.branch.repository;

import com.example.dairy_backend.branch.entity.BusinessSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BusinessSettingRepository extends JpaRepository<BusinessSetting, Long> {
    List<BusinessSetting> findByBranchIdIsNull();
    List<BusinessSetting> findByBranchId(Long branchId);
    Optional<BusinessSetting> findByBranchIdAndSettingKey(Long branchId, String settingKey);
}