package com.example.dairy_backend.branch.service;

import com.example.dairy_backend.branch.dto.BranchDtos.*;
import com.example.dairy_backend.branch.entity.*;
import com.example.dairy_backend.branch.repository.*;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class BranchService {

    private final BranchRepository branchRepo;
    private final BusinessSettingRepository settingRepo;
    private final DeliveryAreaRepository areaRepo;
    private final DeliverySlotRepository slotRepo;
    private final FailureReasonRepository reasonRepo;

    // --- Branches ---
    @Transactional(readOnly = true)
    public List<BranchResponse> listBranches() {
        return branchRepo.findAll().stream().map(this::toBranchResponse).toList();
    }

    @Transactional(readOnly = true)
    public BranchResponse getBranch(Long id) {
        return toBranchResponse(findBranch(id));
    }

    @Transactional
    public BranchResponse createBranch(BranchRequest req) {
        if (branchRepo.existsByCode(req.code().trim().toUpperCase())) {
            throw new BusinessException(ErrorCode.CONFLICT, "Branch code already exists");
        }
        Branch b = new Branch();
        b.setCode(req.code().trim().toUpperCase());
        b.setName(req.name().trim());
        b.setAddress(req.address());
        b.setPhone(req.phone());
        b.setDefault(req.isDefault());
        return toBranchResponse(branchRepo.save(b));
    }

    @Transactional
    public BranchResponse updateBranch(Long id, BranchRequest req) {
        Branch b = findBranch(id);
        b.setName(req.name().trim());
        b.setAddress(req.address());
        b.setPhone(req.phone());
        b.setDefault(req.isDefault());
        return toBranchResponse(branchRepo.save(b));
    }

    @Transactional
    public BranchResponse updateBranchStatus(Long id, ActiveStatus status) {
        Branch b = findBranch(id);
        b.setStatus(status);
        return toBranchResponse(branchRepo.save(b));
    }

    // --- Operational Settings ---
    @Transactional(readOnly = true)
    public Map<String, String> getSettings(Long branchId) {
        Map<String, String> result = new LinkedHashMap<>();
        settingRepo.findByBranchIdIsNull()
                .forEach(s -> result.put(s.getSettingKey(), s.getSettingValue()));
        if (branchId != null) {
            settingRepo.findByBranchId(branchId)
                    .forEach(s -> result.put(s.getSettingKey(), s.getSettingValue()));
        }
        return result;
    }

    @Transactional
    public Map<String, String> updateSettings(SettingsUpdateRequest req) {
        if (req.branchId() != null) {
            findBranch(req.branchId());
        }
        req.settings().forEach((key, value) -> {
            BusinessSetting setting = settingRepo
                    .findByBranchIdAndSettingKey(req.branchId(), key)
                    .orElseGet(() -> {
                        BusinessSetting s = new BusinessSetting();
                        s.setBranchId(req.branchId());
                        s.setSettingKey(key);
                        return s;
                    });
            setting.setSettingValue(value);
            settingRepo.save(setting);
        });
        return getSettings(req.branchId());
    }

    // --- Delivery Areas ---
    @Transactional(readOnly = true)
    public List<DeliveryAreaResponse> listAreas(Long branchId) {
        List<DeliveryArea> areas = branchId != null ? areaRepo.findByBranchId(branchId) : areaRepo.findAll();
        return areas.stream().map(this::toAreaResponse).toList();
    }

    @Transactional
    public DeliveryAreaResponse createArea(DeliveryAreaRequest req) {
        DeliveryArea a = new DeliveryArea();
        a.setBranch(findBranch(req.branchId()));
        a.setName(req.name().trim());
        a.setPincodes(req.pincodes());
        return toAreaResponse(areaRepo.save(a));
    }

    @Transactional
    public DeliveryAreaResponse updateArea(Long id, DeliveryAreaRequest req) {
        DeliveryArea a = areaRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery area not found"));
        a.setBranch(findBranch(req.branchId()));
        a.setName(req.name().trim());
        a.setPincodes(req.pincodes());
        return toAreaResponse(areaRepo.save(a));
    }

    @Transactional
    public void deactivateArea(Long id) {
        DeliveryArea a = areaRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery area not found"));
        a.setStatus(ActiveStatus.INACTIVE);
        areaRepo.save(a);
    }

    // --- Delivery Slots ---
    @Transactional(readOnly = true)
    public List<DeliverySlotResponse> listSlots(Long branchId) {
        List<DeliverySlot> slots = branchId != null ? slotRepo.findByBranchId(branchId) : slotRepo.findAll();
        return slots.stream().map(this::toSlotResponse).toList();
    }

    @Transactional
    public DeliverySlotResponse createSlot(DeliverySlotRequest req) {
        DeliverySlot s = new DeliverySlot();
        s.setBranch(findBranch(req.branchId()));
        s.setName(req.name().trim());
        s.setStartTime(req.startTime());
        s.setEndTime(req.endTime());
        s.setCutoffTime(req.cutoffTime());
        s.setCutoffDaysBefore(req.cutoffDaysBefore());
        return toSlotResponse(slotRepo.save(s));
    }

    @Transactional
    public DeliverySlotResponse updateSlot(Long id, DeliverySlotRequest req) {
        DeliverySlot s = slotRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery slot not found"));
        s.setBranch(findBranch(req.branchId()));
        s.setName(req.name().trim());
        s.setStartTime(req.startTime());
        s.setEndTime(req.endTime());
        s.setCutoffTime(req.cutoffTime());
        s.setCutoffDaysBefore(req.cutoffDaysBefore());
        return toSlotResponse(slotRepo.save(s));
    }

    @Transactional
    public void deactivateSlot(Long id) {
        DeliverySlot s = slotRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery slot not found"));
        s.setStatus(ActiveStatus.INACTIVE);
        slotRepo.save(s);
    }

    // --- Failure Reasons ---
    @Transactional(readOnly = true)
    public List<FailureReasonResponse> listReasons() {
        return reasonRepo.findAll().stream().map(this::toReasonResponse).toList();
    }

    @Transactional
    public FailureReasonResponse createReason(FailureReasonRequest req) {
        String code = req.code().trim().toUpperCase();
        if (reasonRepo.existsByCode(code)) {
            throw new BusinessException(ErrorCode.CONFLICT, "Failure reason code already exists");
        }
        FailureReason r = new FailureReason();
        r.setCode(code);
        r.setLabel(req.label().trim());
        r.setRequiresPhoto(req.requiresPhoto());
        r.setRescheduleAllowed(req.rescheduleAllowed());
        return toReasonResponse(reasonRepo.save(r));
    }

    @Transactional
    public FailureReasonResponse updateReason(Long id, FailureReasonRequest req) {
        FailureReason r = reasonRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Failure reason not found"));
        r.setLabel(req.label().trim());
        r.setRequiresPhoto(req.requiresPhoto());
        r.setRescheduleAllowed(req.rescheduleAllowed());
        return toReasonResponse(reasonRepo.save(r));
    }

    // --- Helpers ---
    public Branch findBranch(Long id) {
        return branchRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
    }

    private BranchResponse toBranchResponse(Branch b) {
        return new BranchResponse(b.getId(), b.getCode(), b.getName(),
                b.getAddress(), b.getPhone(), b.getStatus(), b.isDefault());
    }

    private DeliveryAreaResponse toAreaResponse(DeliveryArea a) {
        return new DeliveryAreaResponse(a.getId(), a.getBranch().getId(),
                a.getName(), a.getPincodes(), a.getStatus());
    }

    private DeliverySlotResponse toSlotResponse(DeliverySlot s) {
        return new DeliverySlotResponse(s.getId(), s.getBranch().getId(), s.getName(),
                s.getStartTime(), s.getEndTime(), s.getCutoffTime(), s.getCutoffDaysBefore(), s.getStatus());
    }

    private FailureReasonResponse toReasonResponse(FailureReason r) {
        return new FailureReasonResponse(r.getId(), r.getCode(), r.getLabel(),
                r.isRequiresPhoto(), r.isRescheduleAllowed(), r.getStatus());
    }
}