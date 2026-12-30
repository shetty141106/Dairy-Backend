package com.example.dairy_backend.common.security;

import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BranchAccessServiceTest {

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final BranchAccessService service = new BranchAccessService(jdbcTemplate);

    @Test
    void ownerCanResolveAnyBranchWithoutDatabaseLookup() {
        CurrentUser owner = user(1L, "OWNER");

        assertEquals(25L, service.resolveBranchId(owner, 25L));
        assertNull(service.resolveBranchId(owner, null));
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void adminHasSameAllBranchScopeAsOwner() {
        CurrentUser admin = user(2L, "ADMIN");

        assertEquals(25L, service.resolveBranchId(admin, 25L));
        assertNull(service.resolveBranchId(admin, null));
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void branchManagerIsRestrictedToAssignedBranch() {
        CurrentUser manager = user(3L, "BRANCH_MANAGER");
        when(jdbcTemplate.queryForObject(
                "SELECT branch_id FROM staff_profiles WHERE user_id = ?", Long.class, 3L))
                .thenReturn(10L);

        assertEquals(10L, service.resolveBranchId(manager, null));
        assertEquals(10L, service.resolveBranchId(manager, 10L));
    }

    @Test
    void branchManagerCannotRequestAnotherBranch() {
        CurrentUser manager = user(3L, "BRANCH_MANAGER");
        when(jdbcTemplate.queryForObject(
                "SELECT branch_id FROM staff_profiles WHERE user_id = ?", Long.class, 3L))
                .thenReturn(10L);

        BusinessException ex = assertThrows(
                BusinessException.class, () -> service.resolveBranchId(manager, 20L));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    void branchManagerWithoutAssignmentIsDenied() {
        CurrentUser manager = user(3L, "BRANCH_MANAGER");
        when(jdbcTemplate.queryForObject(
                "SELECT branch_id FROM staff_profiles WHERE user_id = ?", Long.class, 3L))
                .thenThrow(new EmptyResultDataAccessException(1));

        BusinessException ex = assertThrows(
                BusinessException.class, () -> service.resolveBranchId(manager, null));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    void branchManagerCannotAccessGlobalResource() {
        CurrentUser manager = user(3L, "BRANCH_MANAGER");

        BusinessException ex = assertThrows(
                BusinessException.class, () -> service.assertCanAccessBranch(manager, null));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verifyNoInteractions(jdbcTemplate);
    }

    private CurrentUser user(Long id, String role) {
        return new CurrentUser(id, Set.of(role), Set.of());
    }
}
