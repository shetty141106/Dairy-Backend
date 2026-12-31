package com.example.dairy_backend.delivery.service;

import com.example.dairy_backend.auth.service.AccountActivationService;
import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.entity.DeliveryArea;
import com.example.dairy_backend.branch.repository.BranchRepository;
import com.example.dairy_backend.branch.repository.DeliveryAreaRepository;
import com.example.dairy_backend.common.dto.PageResponse;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.delivery.dto.DeliveryPartnerDtos.*;
import com.example.dairy_backend.delivery.entity.*;
import com.example.dairy_backend.delivery.repository.DeliveryPartnerRepository;
import com.example.dairy_backend.delivery.repository.DeliveryRunRepository;
import com.example.dairy_backend.user.entity.Role;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserActivationStatus;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.RoleRepository;
import com.example.dairy_backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeliveryPartnerService {

    private static final String PARTNER_ROLE = "DELIVERY_PARTNER";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BranchRepository branchRepository;
    private final DeliveryAreaRepository deliveryAreaRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final DeliveryRunRepository deliveryRunRepository;
    private final BranchAccessService branchAccessService;
    private final AccountActivationService accountActivationService;

    @Transactional
    public DeliveryPartnerResponse create(CreateDeliveryPartnerRequest request, CurrentUser actor) {
        String phone = request.phone().trim();
        String email = normalizeEmail(request.email());

        if (userRepository.existsByPhone(phone)) {
            throw new BusinessException(ErrorCode.CONFLICT, "Phone number already registered");
        }
        if (email != null && userRepository.findByEmail(email).isPresent()) {
            throw new BusinessException(ErrorCode.CONFLICT, "Email address already registered");
        }

        Long branchId = branchAccessService.resolveBranchId(actor, request.branchId());
        branchAccessService.assertCanAccessBranch(actor, branchId);
        Branch branch = findActiveBranch(branchId);
        Set<DeliveryArea> areas = resolveAreas(request.areaIds(), branch);

        Role partnerRole = roleRepository.findByCode(PARTNER_ROLE)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "DELIVERY_PARTNER role missing; run database migrations"));

        User user = new User();
        user.setUserType(UserType.DELIVERY);
        user.setFullName(request.fullName().trim());
        user.setPhone(phone);
        user.setEmail(email);
        user.setPasswordHash(null);
        user.setStatus(UserStatus.INACTIVE);
        user.setActivationStatus(UserActivationStatus.PENDING);
        user.getRoles().add(partnerRole);
        user = userRepository.save(user);

        DeliveryPartner partner = new DeliveryPartner();
        partner.setUser(user);
        partner.setBranch(branch);
        partner.setVehicleNo(trimToNull(request.vehicleNo()));
        partner.setLicenseNo(trimToNull(request.licenseNo()));
        partner.setStatus(DeliveryPartnerStatus.ACTIVE);
        partner.setAreas(areas);
        DeliveryPartner saved = deliveryPartnerRepository.save(partner);
        accountActivationService.sendActivationOtp(user);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<DeliveryPartnerResponse> list(Long requestedBranchId,
                                                       DeliveryPartnerStatus status,
                                                       Long areaId, String search,
                                                       Pageable pageable, CurrentUser actor) {
        Long branchId = branchAccessService.resolveBranchId(actor, requestedBranchId);
        if (areaId != null) {
            DeliveryArea area = deliveryAreaRepository.findById(areaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Delivery area not found"));
            branchAccessService.assertCanAccessBranch(actor, area.getBranch().getId());
            if (branchId != null && !branchId.equals(area.getBranch().getId())) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                        "Delivery area does not belong to the selected branch");
            }
        }
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String searchPattern = normalizedSearch.isEmpty() ? "" : "%" + normalizedSearch + "%";
        Page<DeliveryPartnerResponse> result = deliveryPartnerRepository
                .search(branchId, status, areaId, searchPattern, pageable)
                .map(this::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public DeliveryPartnerResponse get(Long userId, CurrentUser actor) {
        DeliveryPartner partner = findPartner(userId);
        assertCanManage(actor, partner);
        return toResponse(partner);
    }

    @Transactional
    public DeliveryPartnerResponse update(Long userId, UpdateDeliveryPartnerRequest request,
                                          CurrentUser actor) {
        DeliveryPartner partner = findPartner(userId);
        assertCanManage(actor, partner);
        assertTargetIsPartner(partner);

        String email = normalizeEmail(request.email());
        if (email != null && userRepository.findByEmail(email)
                .filter(existing -> !existing.getId().equals(userId)).isPresent()) {
            throw new BusinessException(ErrorCode.CONFLICT, "Email address already registered");
        }

        User user = partner.getUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        partner.setVehicleNo(trimToNull(request.vehicleNo()));
        partner.setLicenseNo(trimToNull(request.licenseNo()));
        userRepository.save(user);
        return toResponse(deliveryPartnerRepository.save(partner));
    }

    @Transactional
    public DeliveryPartnerResponse updateStatus(Long userId, DeliveryPartnerStatus status,
                                                CurrentUser actor) {
        DeliveryPartner partner = findPartner(userId);
        assertCanManage(actor, partner);
        assertTargetIsPartner(partner);
        if (status == DeliveryPartnerStatus.ACTIVE
                && partner.getUser().getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "A delivery partner must complete account activation before becoming operationally ACTIVE");
        }
        if (status != DeliveryPartnerStatus.ACTIVE && hasOpenRuns(userId)) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "A partner with an active delivery run cannot be placed on leave or deactivated");
        }
        partner.setStatus(status);
        if (status == DeliveryPartnerStatus.INACTIVE
                && partner.getUser().getActivationStatus() == UserActivationStatus.PENDING) {
            partner.getUser().setActivationStatus(UserActivationStatus.CANCELLED);
            userRepository.save(partner.getUser());
        }
        return toResponse(deliveryPartnerRepository.save(partner));
    }

    @Transactional
    public DeliveryPartnerResponse changeBranch(Long userId, Long newBranchId, CurrentUser actor) {
        if (!branchAccessService.hasBusinessWideAccess(actor)) {
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    "Only OWNER or ADMIN can transfer delivery partners between branches");
        }

        DeliveryPartner partner = findPartner(userId);
        assertTargetIsPartner(partner);
        Branch newBranch = findActiveBranch(newBranchId);
        if (partner.getBranch().getId().equals(newBranchId)) return toResponse(partner);
        if (hasOpenRuns(userId)) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "A partner with an active delivery run cannot be transferred to another branch");
        }

        partner.setBranch(newBranch);
        partner.getAreas().clear();
        return toResponse(deliveryPartnerRepository.save(partner));
    }

    @Transactional
    public DeliveryPartnerResponse updateAreas(Long userId, Set<Long> areaIds, CurrentUser actor) {
        DeliveryPartner partner = findPartner(userId);
        assertCanManage(actor, partner);
        assertTargetIsPartner(partner);
        Set<DeliveryArea> resolvedAreas = resolveAreas(areaIds, partner.getBranch());
        partner.getAreas().clear();
        partner.getAreas().addAll(resolvedAreas);
        return toResponse(partner);
    }

    private Set<DeliveryArea> resolveAreas(Set<Long> areaIds, Branch branch) {
        if (areaIds == null || areaIds.isEmpty()) return new java.util.HashSet<>();
        Set<Long> uniqueIds = Set.copyOf(areaIds);
        Set<DeliveryArea> areas = deliveryAreaRepository.findAllById(uniqueIds).stream()
                .collect(Collectors.toSet());
        if (areas.size() != uniqueIds.size()) {
            throw new ResourceNotFoundException("One or more delivery areas were not found");
        }
        for (DeliveryArea area : areas) {
            if (!area.getBranch().getId().equals(branch.getId())) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                        "All assigned delivery areas must belong to the partner's branch");
            }
            if (area.getStatus() != ActiveStatus.ACTIVE) {
                throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                        "Inactive delivery areas cannot be assigned");
            }
        }
        return areas;
    }

    private boolean hasOpenRuns(Long partnerId) {
        return deliveryRunRepository.existsByDeliveryPartnerIdAndStatusIn(partnerId,
                Set.of(DeliveryRunStatus.ASSIGNED, DeliveryRunStatus.LOADED, DeliveryRunStatus.IN_PROGRESS));
    }

    private void assertCanManage(CurrentUser actor, DeliveryPartner partner) {
        branchAccessService.assertCanAccessBranch(actor, partner.getBranch().getId());
    }

    private void assertTargetIsPartner(DeliveryPartner partner) {
        if (partner.getUser().getUserType() != UserType.DELIVERY
                || partner.getUser().getRoles().stream().map(Role::getCode).noneMatch(PARTNER_ROLE::equals)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Target account is not a delivery partner");
        }
    }

    private Branch findActiveBranch(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        if (branch.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Cannot assign delivery partners to an inactive branch");
        }
        return branch;
    }

    private DeliveryPartner findPartner(Long userId) {
        return deliveryPartnerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner not found"));
    }

    private DeliveryPartnerResponse toResponse(DeliveryPartner partner) {
        User user = partner.getUser();
        return new DeliveryPartnerResponse(
                user.getId(), user.getFullName(), user.getPhone(), user.getEmail(),
                user.getStatus(), partner.getStatus(), partner.getBranch().getId(),
                partner.getBranch().getName(), partner.getVehicleNo(), partner.getLicenseNo(),
                partner.getAreas().stream()
                        .map(area -> new DeliveryAreaSummary(area.getId(), area.getName()))
                        .collect(Collectors.toSet())
        );
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
