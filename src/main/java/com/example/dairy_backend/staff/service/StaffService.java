package com.example.dairy_backend.staff.service;

import com.example.dairy_backend.auth.service.AccountActivationService;
import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.repository.BranchRepository;
import com.example.dairy_backend.common.dto.PageResponse;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.staff.dto.StaffDtos.*;
import com.example.dairy_backend.staff.entity.StaffProfile;
import com.example.dairy_backend.staff.repository.StaffProfileRepository;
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
public class StaffService {

    private static final String STAFF_ROLE = "STAFF";
    private static final Set<String> OWNER_ASSIGNABLE_ROLES = Set.of("STAFF", "BRANCH_MANAGER", "ADMIN");
    private static final Set<String> ADMIN_ASSIGNABLE_ROLES = Set.of("STAFF", "BRANCH_MANAGER");
    private static final Set<String> MANAGER_ASSIGNABLE_ROLES = Set.of("STAFF");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BranchRepository branchRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final BranchAccessService branchAccessService;
    private final AccountActivationService accountActivationService;

    @Transactional
    public StaffResponse create(CreateStaffRequest request, CurrentUser actor) {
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

        Role staffRole = roleRepository.findByCode(STAFF_ROLE)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "STAFF role missing; run database migrations"));

        User user = new User();
        user.setUserType(UserType.STAFF);
        user.setFullName(request.fullName().trim());
        user.setPhone(phone);
        user.setEmail(email);
        user.setPasswordHash(null);
        user.setStatus(UserStatus.INACTIVE);
        user.setActivationStatus(UserActivationStatus.PENDING);
        user.getRoles().add(staffRole);
        user = userRepository.save(user);

        StaffProfile profile = new StaffProfile();
        profile.setUser(user);
        profile.setBranch(branch);
        profile.setDesignation(trimToNull(request.designation()));
        profile.setJoinedOn(request.joinedOn());
        profile.setNotes(trimToNull(request.notes()));
        StaffProfile saved = staffProfileRepository.save(profile);
        accountActivationService.sendActivationOtp(user);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<StaffResponse> list(Long requestedBranchId, UserStatus status,
                                            String roleCode, String search, Pageable pageable,
                                            CurrentUser actor) {
        Long branchId = branchAccessService.resolveBranchId(actor, requestedBranchId);
        String normalizedRole = roleCode == null || roleCode.isBlank()
                ? null : roleCode.trim().toUpperCase(Locale.ROOT);
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String searchPattern = normalizedSearch.isEmpty() ? "" : "%" + normalizedSearch + "%";

        Page<StaffResponse> result = staffProfileRepository
                .search(branchId, status, normalizedRole, searchPattern, pageable)
                .map(this::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public StaffResponse get(Long userId, CurrentUser actor) {
        StaffProfile profile = findProfile(userId);
        assertCanManage(actor, profile);
        return toResponse(profile);
    }

    @Transactional
    public StaffResponse update(Long userId, UpdateStaffRequest request, CurrentUser actor) {
        StaffProfile profile = findProfile(userId);
        assertCanManage(actor, profile);
        assertTargetIsManageable(actor, profile.getUser());

        String email = normalizeEmail(request.email());
        if (email != null && userRepository.findByEmail(email)
                .filter(existing -> !existing.getId().equals(userId)).isPresent()) {
            throw new BusinessException(ErrorCode.CONFLICT, "Email address already registered");
        }

        User user = profile.getUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        profile.setDesignation(trimToNull(request.designation()));
        profile.setJoinedOn(request.joinedOn());
        profile.setNotes(trimToNull(request.notes()));
        userRepository.save(user);
        return toResponse(staffProfileRepository.save(profile));
    }

    @Transactional
    public StaffResponse updateStatus(Long userId, UserStatus status, CurrentUser actor) {
        StaffProfile profile = findProfile(userId);
        assertCanManage(actor, profile);
        assertTargetIsManageable(actor, profile.getUser());

        if (status != UserStatus.INACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Staff activation is only allowed through the OTP activation flow. This endpoint can only deactivate accounts.");
        }
        profile.getUser().setStatus(UserStatus.INACTIVE);
        if (profile.getUser().getActivationStatus() == UserActivationStatus.PENDING) {
            profile.getUser().setActivationStatus(UserActivationStatus.CANCELLED);
        }
        userRepository.save(profile.getUser());
        return toResponse(profile);
    }

    @Transactional
    public StaffResponse changeBranch(Long userId, Long newBranchId, CurrentUser actor) {
        if (!branchAccessService.hasBusinessWideAccess(actor)) {
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    "Only OWNER or ADMIN can transfer staff between branches");
        }

        StaffProfile profile = findProfile(userId);
        assertTargetIsManageable(actor, profile.getUser());
        Branch branch = findActiveBranch(newBranchId);
        profile.setBranch(branch);
        return toResponse(staffProfileRepository.save(profile));
    }

    @Transactional
    public StaffResponse updateRoles(Long userId, Set<String> requestedRoleCodes, CurrentUser actor) {
        StaffProfile profile = findProfile(userId);
        assertCanManage(actor, profile);
        assertTargetIsManageable(actor, profile.getUser());

        Set<String> allowed = allowedRoles(actor);
        Set<String> normalized = requestedRoleCodes.stream()
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());

        if (!allowed.containsAll(normalized)) {
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    "You are not allowed to assign one or more requested roles");
        }

        Set<Role> roles = normalized.stream()
                .map(code -> roleRepository.findByCode(code)
                        .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR,
                                "Unknown role: " + code)))
                .collect(Collectors.toSet());

        profile.getUser().setRoles(roles);
        userRepository.save(profile.getUser());
        return toResponse(profile);
    }

    private void assertCanManage(CurrentUser actor, StaffProfile profile) {
        if (profile.getBranch() == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Staff member has no branch assignment");
        }
        branchAccessService.assertCanAccessBranch(actor, profile.getBranch().getId());
    }

    private void assertTargetIsManageable(CurrentUser actor, User target) {
        Set<String> roles = target.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        if (roles.contains("OWNER")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Owner accounts cannot be managed through staff APIs");
        }
        if (roles.contains("ADMIN") && !actor.roles().contains("OWNER")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Only OWNER can manage an ADMIN account");
        }
        if (roles.contains("BRANCH_MANAGER") && actor.roles().contains("BRANCH_MANAGER")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Branch managers cannot manage another branch manager");
        }
    }

    private Set<String> allowedRoles(CurrentUser actor) {
        if (actor.roles().contains("OWNER")) return OWNER_ASSIGNABLE_ROLES;
        if (actor.roles().contains("ADMIN")) return ADMIN_ASSIGNABLE_ROLES;
        if (actor.roles().contains("BRANCH_MANAGER")) return MANAGER_ASSIGNABLE_ROLES;
        throw new BusinessException(ErrorCode.FORBIDDEN, "You cannot assign staff roles");
    }

    private Branch findActiveBranch(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found"));
        if (branch.getStatus() != ActiveStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Cannot assign staff to an inactive branch");
        }
        return branch;
    }

    private StaffProfile findProfile(Long userId) {
        return staffProfileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));
    }

    private StaffResponse toResponse(StaffProfile profile) {
        User user = profile.getUser();
        return new StaffResponse(
                user.getId(), user.getFullName(), user.getPhone(), user.getEmail(), user.getStatus(),
                profile.getBranch() != null ? profile.getBranch().getId() : null,
                profile.getBranch() != null ? profile.getBranch().getName() : null,
                profile.getDesignation(), profile.getJoinedOn(), profile.getNotes(),
                user.getRoles().stream().map(Role::getCode).collect(Collectors.toSet())
        );
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
