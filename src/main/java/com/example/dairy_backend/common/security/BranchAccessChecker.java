package com.example.dairy_backend.common.security;

import com.example.dairy_backend.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Spring method-security adapter for branch access checks.
 */
@Component("branchAccessChecker")
@RequiredArgsConstructor
public class BranchAccessChecker {

    private final BranchAccessService branchAccessService;

    public boolean canAccess(CurrentUser user, Long branchId) {
        try {
            branchAccessService.assertCanAccessBranch(user, branchId);
            return true;
        } catch (BusinessException ex) {
            return false;
        }
    }
}
