package com.example.dairy_backend.staff.service;

import com.example.dairy_backend.auth.service.AccountActivationService;
import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.repository.BranchRepository;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.staff.dto.StaffDtos.CreateStaffRequest;
import com.example.dairy_backend.staff.entity.StaffProfile;
import com.example.dairy_backend.staff.repository.StaffProfileRepository;
import com.example.dairy_backend.user.entity.Role;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserActivationStatus;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.RoleRepository;
import com.example.dairy_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StaffServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final BranchRepository branches = mock(BranchRepository.class);
    private final StaffProfileRepository profiles = mock(StaffProfileRepository.class);
    private final BranchAccessService branchAccess = mock(BranchAccessService.class);
    private final AccountActivationService activationService = mock(AccountActivationService.class);

    private final StaffService service = new StaffService(users, roles, branches, profiles, branchAccess, activationService);

    @Test
    void createRegistersInactiveStaffWithDefaultStaffRole() {
        CurrentUser owner = new CurrentUser(1L, Set.of("OWNER"), Set.of());
        Role staffRole = new Role();
        staffRole.setCode("STAFF");
        Branch branch = new Branch();
        branch.setId(10L);
        branch.setName("Main");
        branch.setStatus(ActiveStatus.ACTIVE);

        when(users.existsByPhone("9876543210")).thenReturn(false);
        when(branchAccess.resolveBranchId(owner, 10L)).thenReturn(10L);
        when(roles.findByCode("STAFF")).thenReturn(Optional.of(staffRole));
        when(branches.findById(10L)).thenReturn(Optional.of(branch));
        when(users.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(50L);
            return user;
        });
        when(profiles.save(any(StaffProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(new CreateStaffRequest(
                " Rahul Sharma ", "9876543210", null, 10L,
                " Inventory Executive ", null, null), owner);

        assertEquals(50L, response.userId());
        assertEquals("Rahul Sharma", response.fullName());
        assertEquals(UserStatus.INACTIVE, response.status());
        verify(activationService).sendActivationOtp(any(User.class));
        assertEquals(UserType.STAFF, capturedUserType());
        assertEquals(Set.of("STAFF"), response.roles());
        verify(branchAccess).resolveBranchId(owner, 10L);
        verify(branchAccess).assertCanAccessBranch(owner, 10L);
    }

    private UserType capturedUserType() {
        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        return captor.getValue().getUserType();
    }

    @Test
    void rejectsInactiveBranch() {
        CurrentUser owner = new CurrentUser(1L, Set.of("OWNER"), Set.of());
        Branch branch = new Branch();
        branch.setId(10L);
        branch.setStatus(ActiveStatus.INACTIVE);
        when(users.existsByPhone("9876543210")).thenReturn(false);
        when(branchAccess.resolveBranchId(owner, 10L)).thenReturn(10L);
        when(roles.findByCode("STAFF")).thenReturn(Optional.of(new Role()));
        when(branches.findById(10L)).thenReturn(Optional.of(branch));

        assertThrows(RuntimeException.class, () -> service.create(new CreateStaffRequest(
                "Rahul", "9876543210", null, 10L, null, null, null), owner));
        verify(users, never()).save(any());
    }
}
