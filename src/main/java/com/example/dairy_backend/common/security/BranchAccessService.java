package com.example.dairy_backend.common.security;

import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Resolves and validates the branch scope of an authenticated user.
 *
 * OWNER and ADMIN are business-wide roles. A BRANCH_MANAGER is limited
 * to the branch assigned in staff_profiles. Other roles cannot use
 * administrative branch-scoped operations.
 */
@Service
@RequiredArgsConstructor
public class BranchAccessService {

    private static final String FIND_STAFF_BRANCH_SQL =
            "SELECT branch_id FROM staff_profiles WHERE user_id = ?";

    private final JdbcTemplate jdbcTemplate;

    /**
     * Returns the effective branch filter for a list operation.
     * A null result means the caller has business-wide access.
     */
    public Long resolveBranchId(CurrentUser user, Long requestedBranchId) {
        requireAuthenticatedUser(user);

        if (hasBusinessWideAccess(user)) {
            return requestedBranchId;
        }

        if (!hasRole(user, "BRANCH_MANAGER")) {
            throw forbidden("Your role cannot access branch operations");
        }

        Long assignedBranchId = findAssignedBranchId(user.userId());
        if (assignedBranchId == null) {
            throw forbidden("No branch is assigned to this branch manager");
        }

        if (requestedBranchId != null && !assignedBranchId.equals(requestedBranchId)) {
            throw forbidden("You cannot access another branch");
        }

        return assignedBranchId;
    }

    /**
     * Validates access to a specific branch-owned resource.
     * Null branch IDs represent global resources and are restricted
     * to OWNER and ADMIN.
     */
    public void assertCanAccessBranch(CurrentUser user, Long resourceBranchId) {
        requireAuthenticatedUser(user);

        if (hasBusinessWideAccess(user)) {
            return;
        }

        if (resourceBranchId == null) {
            throw forbidden("Global resources are restricted to OWNER and ADMIN");
        }

        resolveBranchId(user, resourceBranchId);
    }

    public boolean hasBusinessWideAccess(CurrentUser user) {
        return hasRole(user, "OWNER") || hasRole(user, "ADMIN");
    }

    private Long findAssignedBranchId(Long userId) {
        try {
            return jdbcTemplate.queryForObject(FIND_STAFF_BRANCH_SQL, Long.class, userId);
        } catch (EmptyResultDataAccessException ex) {
            return null;
        }
    }

    private boolean hasRole(CurrentUser user, String role) {
        return user.roles() != null && user.roles().contains(role);
    }

    private void requireAuthenticatedUser(CurrentUser user) {
        if (user == null || user.userId() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
    }

    private BusinessException forbidden(String message) {
        return new BusinessException(ErrorCode.FORBIDDEN, message);
    }
}
