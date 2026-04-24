package com.latticematrix.matrixestate.util;

import com.latticematrix.matrixestate.entity.Lead;
import com.latticematrix.matrixestate.entity.User;
import com.latticematrix.matrixestate.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthUtil {

    private final UserRepository userRepository;

    // =========================================================================
    // 1. CORE AUTHENTICATION HELPERS
    // =========================================================================
    public User getLoggedInUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("User is not authenticated");
        }

        // In Email-Only login, authentication.getName() returns the EMAIL
        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found in DB with email: " + email));

        if (!user.isActive()) {
            throw new AccessDeniedException("Your account has been deactivated. Please contact the administrator.");
        }

        return user;
    }

    public String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return "SYSTEM";
        }
        return authentication.getName();
    }

    public String getLoggedInRole() {
        return getLoggedInUser()
                .getRoles()
                .iterator()
                .next()
                .getName();
    }

    public Long getLoggedInCompanyIdOrNull() {
        User user = getLoggedInUser();
        return (user.getCompany() != null) ? user.getCompany().getId() : null;
    }

    public Long getLoggedInCompanyId() {
        User user = getLoggedInUser();
        return (user.getCompany() != null) ? user.getCompany().getId() : null;
    }

    public boolean hasRole(String role) {
        return getLoggedInUser()
                .getRoles()
                .stream()
                .anyMatch(r -> r.getName().equalsIgnoreCase(role));
    }

    public boolean hasAnyRole(String... roles) {
        String currentRole = getLoggedInRole();
        if (currentRole == null) return false;

        for (String role : roles) {
            if (currentRole.equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }

    // =========================================================================
    // 2. GENERIC SECURITY CHECKS
    // =========================================================================

    public void assertSameCompanyOrSuper(Long targetCompanyId) {
        if (hasRole("SUPER_ADMIN")) return;

        Long myCompanyId = getLoggedInCompanyId();

        if (targetCompanyId == null) {
            throw new SecurityException("Access denied: Target has no company, and you are not Super Admin.");
        }

        if (!targetCompanyId.equals(myCompanyId)) {
            throw new SecurityException("Access denied: You cannot access other company data.");
        }
    }

    // =========================================================================
    // 3. ENTITY SPECIFIC PERMISSIONS (LEAD)
    // =========================================================================

    /**
     * Checks if the user is allowed to VIEW a lead.
     * Rules:
     * - Super Admin: YES
     * - Different Company: NO
     * - Admin: YES
     * - Manager: YES (if Own Lead OR Lead of Subordinate)
     * - Associate: YES (if Own Lead)
     */
    public void checkLeadReadPermissions(Lead lead) {
        User user = getLoggedInUser();
        String role = getLoggedInRole();

        // 1. Super Admin
        if ("SUPER_ADMIN".equals(role)) return;

        // 2. Company Mismatch
        if (!user.getCompany().getId().equals(lead.getCompany().getId())) {
            throw new AccessDeniedException("Access Denied: This lead belongs to another company.");
        }

        // 3. Admin
        if (role.contains("ADMIN")) return;

        // 4. Manager
        if (role.contains("MANAGER")) {
            // Allowed if: Assigned to Me OR Assigned to my Associate
            if (isAssignedToUserOrSubordinate(lead, user)) return;

            // Fallback: If unassigned, managers can usually view
            if (lead.getAssignee() == null) return;

            throw new AccessDeniedException("Access Denied: You do not manage this lead.");
        }

        // 5. Associate
        if (role.contains("ASSOCIATE")) {
            if (lead.getAssignee() == null || !lead.getAssignee().getId().equals(user.getId())) {
                throw new AccessDeniedException("Access Denied: You can only view leads assigned to you.");
            }
        }
    }

    /**
     * Checks if the user is allowed to UPDATE a lead.
     * Rules similar to READ, but stricter for Managers (usually).
     */
    public void checkLeadUpdatePermissions(Lead lead) {
        User user = getLoggedInUser();
        String role = getLoggedInRole();

        if ("SUPER_ADMIN".equals(role)) return;

        if (!user.getCompany().getId().equals(lead.getCompany().getId())) {
            throw new AccessDeniedException("Access Denied: Company mismatch.");
        }

        if (role.contains("ADMIN")) return;

        if (role.contains("MANAGER")) {
            if (isAssignedToUserOrSubordinate(lead, user)) return;
            if (lead.getAssignee() == null) return; // Can pick up unassigned leads
            throw new AccessDeniedException("Access Denied: You cannot update leads outside your team.");
        }

        if (role.contains("ASSOCIATE")) {
            if (lead.getAssignee() == null || !lead.getAssignee().getId().equals(user.getId())) {
                throw new AccessDeniedException("Access Denied: You can only update your own leads.");
            }
        }
    }

    // Helper: Checks if lead belongs to User OR User's Direct Report
    private boolean isAssignedToUserOrSubordinate(Lead lead, User manager) {
        if (lead.getAssignee() == null) return false;

        // 1. Assigned directly to Manager
        if (lead.getAssignee().getId().equals(manager.getId())) return true;

        // 2. Assigned to an Associate managed by this Manager
        User assignee = lead.getAssignee();
        return assignee.getManager() != null && assignee.getManager().getId().equals(manager.getId());
    }

    public Long determineTargetCompanyId(Long requestedCompanyId) {
        if (hasRole("SUPER_ADMIN")) {
            return requestedCompanyId;
        }
        return getLoggedInCompanyId();
    }
}