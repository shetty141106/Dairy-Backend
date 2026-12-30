package com.example.dairy_backend.delivery.service;

import com.example.dairy_backend.auth.service.AccountActivationService;
import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.branch.entity.DeliveryArea;
import com.example.dairy_backend.branch.repository.BranchRepository;
import com.example.dairy_backend.branch.repository.DeliveryAreaRepository;
import com.example.dairy_backend.common.security.BranchAccessService;
import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.delivery.dto.DeliveryPartnerDtos.CreateDeliveryPartnerRequest;
import com.example.dairy_backend.delivery.entity.DeliveryPartner;
import com.example.dairy_backend.delivery.repository.DeliveryPartnerRepository;
import com.example.dairy_backend.delivery.repository.DeliveryRunRepository;
import com.example.dairy_backend.user.entity.Role;
import com.example.dairy_backend.user.entity.User;
import com.example.dairy_backend.user.entity.UserStatus;
import com.example.dairy_backend.user.entity.UserType;
import com.example.dairy_backend.user.repository.RoleRepository;
import com.example.dairy_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DeliveryPartnerServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final BranchRepository branches = mock(BranchRepository.class);
    private final DeliveryAreaRepository areas = mock(DeliveryAreaRepository.class);
    private final DeliveryPartnerRepository partners = mock(DeliveryPartnerRepository.class);
    private final DeliveryRunRepository runs = mock(DeliveryRunRepository.class);
    private final BranchAccessService branchAccess = mock(BranchAccessService.class);
    private final AccountActivationService activationService = mock(AccountActivationService.class);

    private final DeliveryPartnerService service = new DeliveryPartnerService(
            users, roles, branches, areas, partners, runs, branchAccess, activationService);

    @Test
    void createRegistersInactiveDeliveryAccountAndMapsBranchArea() {
        CurrentUser owner = new CurrentUser(1L, Set.of("OWNER"), Set.of());
        Branch branch = activeBranch(10L);
        DeliveryArea area = activeArea(20L, branch);
        Role role = new Role();
        role.setCode("DELIVERY_PARTNER");

        when(users.existsByPhone("9876543210")).thenReturn(false);
        when(branchAccess.resolveBranchId(owner, 10L)).thenReturn(10L);
        when(branches.findById(10L)).thenReturn(Optional.of(branch));
        when(areas.findAllById(Set.of(20L))).thenReturn(List.of(area));
        when(roles.findByCode("DELIVERY_PARTNER")).thenReturn(Optional.of(role));
        when(users.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(50L);
            return user;
        });
        when(partners.save(any(DeliveryPartner.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(new CreateDeliveryPartnerRequest(
                " Rahul Sharma ", "9876543210", "RAHUL@example.com",
                10L, " MH04AB1234 ", " MH123456789 ", Set.of(20L)), owner);

        assertEquals(50L, response.userId());
        assertEquals("Rahul Sharma", response.fullName());
        assertEquals("rahul@example.com", response.email());
        assertEquals(UserStatus.INACTIVE, response.accountStatus());
        verify(activationService).sendActivationOtp(any(User.class));
        assertEquals(10L, response.branchId());
        assertEquals(Set.of(20L), response.areas().stream().map(a -> a.id()).collect(java.util.stream.Collectors.toSet()));
        verify(users).save(argThat(user -> user.getUserType() == UserType.DELIVERY
                && user.getStatus() == UserStatus.INACTIVE
                && user.getPasswordHash() == null
                && user.getRoles().stream().anyMatch(r -> r.getCode().equals("DELIVERY_PARTNER"))));
    }

    @Test
    void rejectsAreaFromDifferentBranch() {
        CurrentUser owner = new CurrentUser(1L, Set.of("OWNER"), Set.of());
        Branch selectedBranch = activeBranch(10L);
        Branch otherBranch = activeBranch(11L);
        DeliveryArea foreignArea = activeArea(20L, otherBranch);

        when(users.existsByPhone("9876543210")).thenReturn(false);
        when(branchAccess.resolveBranchId(owner, 10L)).thenReturn(10L);
        when(branches.findById(10L)).thenReturn(Optional.of(selectedBranch));
        when(areas.findAllById(Set.of(20L))).thenReturn(List.of(foreignArea));

        assertThrows(RuntimeException.class, () -> service.create(new CreateDeliveryPartnerRequest(
                "Rahul", "9876543210", null, 10L, null, null, Set.of(20L)), owner));
        verify(users, never()).save(any());
    }

    @Test
    void rejectsDuplicatePhone() {
        CurrentUser owner = new CurrentUser(1L, Set.of("OWNER"), Set.of());
        when(users.existsByPhone("9876543210")).thenReturn(true);

        assertThrows(RuntimeException.class, () -> service.create(new CreateDeliveryPartnerRequest(
                "Rahul", "9876543210", null, 10L, null, null, Set.of()), owner));
        verify(branches, never()).findById(any());
        verify(users, never()).save(any());
    }

    private Branch activeBranch(Long id) {
        Branch branch = new Branch();
        branch.setId(id);
        branch.setName("Branch " + id);
        branch.setStatus(ActiveStatus.ACTIVE);
        return branch;
    }

    private DeliveryArea activeArea(Long id, Branch branch) {
        DeliveryArea area = new DeliveryArea();
        area.setId(id);
        area.setName("Area " + id);
        area.setBranch(branch);
        area.setStatus(ActiveStatus.ACTIVE);
        return area;
    }
}
