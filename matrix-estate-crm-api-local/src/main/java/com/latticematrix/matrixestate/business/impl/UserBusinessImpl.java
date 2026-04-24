package com.latticematrix.matrixestate.business.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
// import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.latticematrix.matrixestate.business.UserBusiness;
import com.latticematrix.matrixestate.entity.Company;
import com.latticematrix.matrixestate.entity.Property;
import com.latticematrix.matrixestate.entity.Role;
import com.latticematrix.matrixestate.entity.User;
import com.latticematrix.matrixestate.model.AssignmentRequest;
import com.latticematrix.matrixestate.model.PaginationRequest;
import com.latticematrix.matrixestate.model.RegisterRequest;
import com.latticematrix.matrixestate.model.UserInfo;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.repository.CompanyRepository;
import com.latticematrix.matrixestate.repository.LeadRepository;
import com.latticematrix.matrixestate.repository.PropertyRepository;
import com.latticematrix.matrixestate.repository.RoleRepository;
import com.latticematrix.matrixestate.repository.UserRepository;
import com.latticematrix.matrixestate.util.AuthUtil;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UserBusinessImpl implements UserBusiness {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final RoleRepository roleRepository;
    private final LeadRepository leadRepository;
    private final PropertyRepository propertyRepository;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper mapper;
    private final AuthUtil authUtil;
    private final EmailService emailService;

    private static final String PHONE_REGEX = "^\\d{10}$";
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

    // ==================================================================================
    // 1. USER CREATION
    // ==================================================================================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserInfo createUserBasedOnRole(RegisterRequest request) {
        User creator = authUtil.getLoggedInUser();
        String creatorRole = authUtil.getLoggedInRole();
        String targetRole = request.getRole() != null ? request.getRole().toUpperCase() : "";

        log.info("Initiating User Creation | Creator: {} | Target Role: {} | Email: {}",
                creator.getEmail(), targetRole, request.getEmail());

        // 1. Validate Permissions
        validateCreatorPermissions(creatorRole, targetRole);

        // 2. Validate Company Context
        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new EntityNotFoundException("Target Company not found"));

        if (!"SUPER_ADMIN".equals(creatorRole)) {
            authUtil.assertSameCompanyOrSuper(company.getId());
        }

        if (!company.getActive()) {
            throw new IllegalStateException("Cannot create User. The Company is currently INACTIVE.");
        }

        // 3. Validate Inputs
        validateUserInputs(request, company.getId(), null); // null ID implies new user

        Role role = roleRepository.findByName(targetRole)
                .orElseThrow(() -> new EntityNotFoundException("Role '" + targetRole + "' not found."));

        // 4. Resolve Manager
        User reportingManager = resolveReportingManager(creator, creatorRole, request.getManagerId(), company.getId());

        // 5. Build User Entity
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required for new users.");
        }

        User newUser = User.builder()
                .employeeId(request.getEmployeeId())
                .name(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .password(passwordEncoder.encode(request.getPassword()))
                .company(company)
                .roles(new HashSet<>(Collections.singleton(role)))
                .manager(reportingManager)
                .active(true)
                .locked(false)
                .build();

        User savedUser = userRepository.save(newUser);

        // 6.(Auto-assign & Email)
        if ("ASSOCIATE".equals(targetRole) && reportingManager != null) {
            autoAssignManagerPropertiesToAssociate(reportingManager, savedUser);
        }

        sendWelcomeEmailSafe(savedUser, request.getPassword());

        return mapper.toUserInfo(savedUser);
    }

    // ==================================================================================
    // 2. USER MANAGEMENT (UPDATE / STATUS)
    // ==================================================================================

    @Override
    public UserInfo updateUser(Long userId, RegisterRequest request) {
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        // 1. Security & Permission Checks
        if (isSuperAdmin(targetUser) && !authUtil.getLoggedInUser().getId().equals(targetUser.getId())) {
            throw new AccessDeniedException("Cannot modify Super Admin details.");
        }
        authUtil.assertSameCompanyOrSuper(targetUser.getCompany().getId());

        // 2. Validate & Apply Basic Updates
        if (hasChanged(request.getEmail(), targetUser.getEmail())) {
            validateFormat("Email", request.getEmail(), EMAIL_REGEX);
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("Email '" + request.getEmail() + "' is already in use.");
            }
            targetUser.setEmail(request.getEmail());
        }

        if (hasChanged(request.getPhone(), targetUser.getPhone())) {
            validateFormat("Phone", request.getPhone(), PHONE_REGEX);
            if (userRepository.existsByPhone(request.getPhone())) {
                throw new IllegalArgumentException("Phone number '" + request.getPhone() + "' is already in use.");
            }
            targetUser.setPhone(request.getPhone());
        }

        if (hasChanged(request.getEmployeeId(), targetUser.getEmployeeId())) {
            if (userRepository.existsByCompanyIdAndEmployeeId(targetUser.getCompany().getId(),
                    request.getEmployeeId())) {
                throw new IllegalArgumentException(
                        "Employee ID '" + request.getEmployeeId() + "' already exists in this company.");
            }
            targetUser.setEmployeeId(request.getEmployeeId());
        }

        if (request.getFullName() != null)
            targetUser.setName(request.getFullName());

        // 3. Manager Update Logic (Added)
        if (request.getManagerId() != null) {
            boolean isManagerChanging = targetUser.getManager() == null ||
                    !targetUser.getManager().getId().equals(request.getManagerId());

            if (isManagerChanging) {
                User newManager = userRepository.findById(request.getManagerId())
                        .orElseThrow(() -> new EntityNotFoundException("New Manager not found"));

                // Validate New Manager
                if (!newManager.getCompany().getId().equals(targetUser.getCompany().getId())) {
                    throw new IllegalArgumentException("Cannot assign a manager from a different company.");
                }
                if (!newManager.isActive()) {
                    throw new IllegalArgumentException("Cannot assign an inactive manager.");
                }

                boolean hasManagerRole = newManager.getRoles().stream()
                        .anyMatch(r -> r.getName().contains("MANAGER"));

                if (!hasManagerRole) {
                    throw new IllegalArgumentException("Selected user does not have the MANAGER role.");
                }

                targetUser.setManager(newManager);

                // Ensure the associate gets access to the new manager's properties
                autoAssignManagerPropertiesToAssociate(newManager, targetUser);
            }
        }

        // 4. Role Updates (Admin Only)
        if (authUtil.hasAnyRole("ADMIN", "SUPER_ADMIN") && request.getRole() != null) {
            updateUserRole(targetUser, request.getRole());
        }

        return mapper.toUserInfo(userRepository.save(targetUser));
    }

    @Override
    public void manageUserStatus(Long userId, String action) {
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        // authUtil.getLoggedInUser() will now throw AccessDeniedException if CURRENT
        // user is inactive
        User currentUser = authUtil.getLoggedInUser();
        String currentRole = authUtil.getLoggedInRole();

        // 1. Security Checks
        if (isSuperAdmin(targetUser))
            throw new AccessDeniedException("Cannot modify status of a Super Admin.");
        if (currentUser.getId().equals(targetUser.getId()))
            throw new AccessDeniedException("You cannot deactivate your own account.");

        // Scope Checks
        if (!"SUPER_ADMIN".equals(currentRole)) {
            if (!currentUser.getCompany().getId().equals(targetUser.getCompany().getId())) {
                throw new AccessDeniedException("Access Denied: Cross-company modification attempted.");
            }
            if (currentRole.contains("MANAGER") && !isAssociate(targetUser)) {
                throw new AccessDeniedException("Managers can only manage Associates.");
            }
        }

        boolean activate = "ACTIVATE".equalsIgnoreCase(action);

        // 2. NEW CHANGE: SAFE DEACTIVATION CHECKS
        // Only run these checks if we are attempting to DEACTIVATE (active=false)
        if (!activate) {

            // A. Check Active Leads (Revenue Risk)
            long activeLeads = leadRepository.countActiveLeads(targetUser.getId());
            if (activeLeads > 0) {
                throw new IllegalStateException("Cannot deactivate user. They have " + activeLeads
                        + " active leads. Please reassign them first.");
            }

            // B. Check Subordinates (Hierarchy Risk - For Managers)
            long activeSubordinates = userRepository.countActiveSubordinates(targetUser.getId());
            if (activeSubordinates > 0) {
                throw new IllegalStateException("Cannot deactivate user. They are the Manager for " + activeSubordinates
                        + " active associates. Please reassign the team first.");
            }

            // C. Check Last Admin (Lockout Risk - For Admins)
            boolean isAdmin = targetUser.getRoles().stream().anyMatch(r -> r.getName().contains("ADMIN"));
            if (isAdmin) {
                long adminCount = userRepository.countActiveAdmins(targetUser.getCompany().getId());
                if (adminCount <= 1) {
                    throw new IllegalStateException("Cannot deactivate the only remaining Admin for this company.");
                }
            }
        }

        // 3. Action Execution
        if (activate && !targetUser.getCompany().getActive()) {
            throw new IllegalStateException("Cannot Activate User. Parent Company is INACTIVE.");
        }

        targetUser.setActive(activate);
        userRepository.save(targetUser);
        log.info("User {} status updated to {}", userId, activate ? "ACTIVE" : "INACTIVE");
    }

    @Override
    public void assignPropertiesToManager(AssignmentRequest request) {
        if (!authUtil.hasAnyRole("ADMIN", "SUPER_ADMIN")) {
            throw new AccessDeniedException("Only Admins can assign properties.");
        }

        User targetUser = userRepository.findById(request.getManagerId())
                .orElseThrow(() -> new EntityNotFoundException("Target user not found"));

        boolean isManager = targetUser.getRoles().stream()
                .anyMatch(r -> r.getName().contains("MANAGER"));

        if (!isManager) {
            throw new IllegalArgumentException("User " + targetUser.getName() + " is not a Manager.");
        }

        if (!targetUser.isActive())
            throw new IllegalStateException("Cannot assign properties to an inactive user.");

        List<Property> propertiesToAdd = propertyRepository.findAllById(request.getPropertyIds());

        // Validate ownership before assignment
        for (Property property : propertiesToAdd) {
            if (!property.getCompany().getId().equals(targetUser.getCompany().getId())) {
                throw new IllegalArgumentException("Property " + property.getId() + " belongs to a different company.");
            }
            property.getManagers().add(targetUser);
        }

        propertyRepository.saveAll(propertiesToAdd);
    }

    // ==================================================================================
    // 3. SEARCH & RETRIEVAL (OPTIMIZED)
    // ==================================================================================

    @Override
    @Transactional(readOnly = true)
    public Page<UserInfo> listUsersByCompany(Long companyId, PaginationRequest pageInfo) {
        Pageable pageable = PageRequest.of(pageInfo.getPage(), pageInfo.getSize(),
                Sort.by(Sort.Direction.fromString(pageInfo.getDirection()), pageInfo.getSortBy()));

        SearchParams params = buildSearchParams(companyId, null, null, null);

        return userRepository.searchUsers(
                params.companyId,
                params.currentUserId,
                params.managerRestrictionId,
                params.status,
                params.searchTerm,
                params.targetRole,
                params.excludeRoles,
                pageable).map(mapper::toUserInfo);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserInfo> searchUsers(String role, String companyName, Long companyId, Long managerId,
            String searchTerm, Boolean active, int page, int size) {
        User loggedInUser = authUtil.getLoggedInUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());

        Long targetCompanyId;
        List<String> excludedRoles = new ArrayList<>();
        Long restrictionManagerId = null;

        if (authUtil.hasRole("SUPER_ADMIN")) {
            targetCompanyId = companyId;
        } else if (authUtil.hasRole("ADMIN")) {
            if (loggedInUser.getCompany() == null) {
                throw new IllegalStateException("User is not associated with any company");
            }
            targetCompanyId = loggedInUser.getCompany().getId();

            excludedRoles.add("SUPER_ADMIN");
            excludedRoles.add("ADMIN");
        } else if (authUtil.hasRole("MANAGER")) {
            if (loggedInUser.getCompany() == null) {
                throw new IllegalStateException("User is not associated with any company");
            }
            targetCompanyId = loggedInUser.getCompany().getId();

            excludedRoles.add("SUPER_ADMIN");
            excludedRoles.add("ADMIN");
            excludedRoles.add("MANAGER");

            restrictionManagerId = loggedInUser.getId();
        } else {
            if (loggedInUser.getCompany() == null) {
                throw new IllegalStateException("User is not associated with any company");
            }
            targetCompanyId = loggedInUser.getCompany().getId();

            excludedRoles.add("SUPER_ADMIN");
            excludedRoles.add("ADMIN");
            excludedRoles.add("MANAGER");

            restrictionManagerId = loggedInUser.getId();
        }

        String statusParam = null;
        if (active != null) {
            statusParam = active ? "ACTIVE" : "INACTIVE";
        }

        List<String> finalExcludedRoles = excludedRoles.isEmpty() ? null : excludedRoles;

        Page<User> userPage = userRepository.searchUsers(
                targetCompanyId,
                loggedInUser.getId(),
                restrictionManagerId,
                statusParam,
                searchTerm,
                role,
                finalExcludedRoles,
                pageable);

        return userPage.map(mapper::toUserInfo);
    }

    @Override
    public List<UserInfo> getAllUsersByCompany(Long companyId) {
        SearchParams params = buildSearchParams(companyId, null, null, "ACTIVE");

        return userRepository.searchUsers(
                params.companyId,
                params.currentUserId,
                params.managerRestrictionId,
                params.status,
                params.searchTerm,
                params.targetRole,
                params.excludeRoles,
                Pageable.unpaged()).getContent().stream().map(mapper::toUserInfo).collect(Collectors.toList());
    }

    // ==================================================================================
    // 4. HELPER LOGIC (INTERNAL)
    // ==================================================================================

    /**
     * Centralized validation for user creation inputs.
     */
    private void validateUserInputs(RegisterRequest request, Long companyId, Long existingUserId) {
        // Regex Checks
        validateFormat("Email", request.getEmail(), EMAIL_REGEX);
        validateFormat("Phone", request.getPhone(), PHONE_REGEX);

        // Employee ID Uniqueness
        if (request.getEmployeeId() != null && !request.getEmployeeId().isBlank()) {
            if (userRepository.existsByCompanyIdAndEmployeeId(companyId, request.getEmployeeId())) {
                throw new IllegalArgumentException("Employee ID '" + request.getEmployeeId() + "' already exists.");
            }
        }

        // Email Uniqueness
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email '" + request.getEmail() + "' is already in use.");
        }

        // Phone Uniqueness
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new IllegalArgumentException("Phone number '" + request.getPhone() + "' is already in use.");
        }
    }

    private void validateCreatorPermissions(String creatorRole, String targetRole) {
        switch (creatorRole) {
            case "SUPER_ADMIN" -> {
            }
            case "ADMIN" -> {
                if (!Set.of("ADMIN", "MANAGER", "ASSOCIATE").contains(targetRole)) {
                    throw new AccessDeniedException("Admins can only create ADMIN, MANAGER, or ASSOCIATE roles.");
                }
            }
            case "MANAGER" -> {
                if (!"ASSOCIATE".equals(targetRole)) {
                    throw new AccessDeniedException("Managers can only create ASSOCIATE roles.");
                }
            }
            default -> throw new AccessDeniedException("Insufficient permissions to create users.");
        }
    }

    private User resolveReportingManager(User creator, String creatorRole, Long requestedManagerId, Long companyId) {
        if (creatorRole.contains("MANAGER")) {
            return creator; // Manager creating user -> Manager is self
        }

        if (requestedManagerId != null) {
            User manager = userRepository.findById(requestedManagerId)
                    .orElseThrow(() -> new EntityNotFoundException("Selected Manager not found"));

            if (!manager.getCompany().getId().equals(companyId)) {
                throw new IllegalArgumentException("Selected Manager belongs to a different company.");
            }
            if (manager.getRoles().stream().noneMatch(r -> r.getName().contains("MANAGER"))) {
                throw new IllegalArgumentException("User ID " + requestedManagerId + " does not have MANAGER role.");
            }
            return manager;
        }
        return null;
    }

    private void autoAssignManagerPropertiesToAssociate(User manager, User associate) {
        log.info("Auto-assigning properties from Manager ID {} to Associate ID {}", manager.getId(), associate.getId());
        List<Property> managerProperties = propertyRepository.findByManagersIdAndActiveTrue(manager.getId());

        if (!managerProperties.isEmpty()) {
            for (Property p : managerProperties) {
                p.getAssignedAssociates().add(associate);
            }
            propertyRepository.saveAll(managerProperties);
        }
    }

    private void sendWelcomeEmailSafe(User user, String rawPassword) {
        try {
            log.info("Sending welcome email to: {}", user.getEmail());
            emailService.sendWelcomeEmailWithCredentials(user.getEmail(), user.getName(), user.getEmail(), rawPassword);
        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}", user.getEmail(), e.getMessage());
            // We do not rethrow, as user creation should succeed even if email fails
        }
    }

    private void updateUserRole(User user, String roleName) {
        String cleanRole = roleName.toUpperCase().replace("ROLE_", "");
        if ("SUPER_ADMIN".equals(cleanRole))
            throw new AccessDeniedException("Cannot assign Super Admin role.");

        Role newRole = roleRepository.findByName(cleanRole)
                .orElseThrow(() -> new EntityNotFoundException("Role '" + cleanRole + "' not found."));

        user.setRoles(new HashSet<>(Collections.singletonList(newRole)));
    }

    private SearchParams buildSearchParams(Long requestedCompanyId, String searchTerm, String role, String status) {
        User loggedInUser = authUtil.getLoggedInUser();
        String myRole = authUtil.getLoggedInRole();

        Long targetCompanyId;
        if (authUtil.hasRole("SUPER_ADMIN")) {
            targetCompanyId = requestedCompanyId;
        } else {
            targetCompanyId = loggedInUser.getCompany().getId();
            if (requestedCompanyId != null && !requestedCompanyId.equals(targetCompanyId)) {
                throw new AccessDeniedException("Cannot view users of another company.");
            }
        }

        Long managerRestrictionId = myRole.contains("MANAGER") ? loggedInUser.getId() : null;
        List<String> excludeRoles = new ArrayList<>();

        if (myRole.contains("ADMIN") && !myRole.contains("SUPER")) {
            excludeRoles.add("SUPER_ADMIN");
            excludeRoles.add("ADMIN"); // Business Rule: Admins usually don't manage other Admins
        }

        return new SearchParams(
                targetCompanyId,
                loggedInUser.getId(),
                managerRestrictionId,
                (status == null || "ALL".equalsIgnoreCase(status)) ? null : status.toUpperCase(),
                (searchTerm != null && !searchTerm.isBlank()) ? searchTerm : null,
                (role != null && !"ALL".equalsIgnoreCase(role)) ? role : null,
                excludeRoles);
    }

    // ==================================================================================
    // 5. UTILITY & SECURITY
    // ==================================================================================

    @Override
    public UserInfo getCurrentUser() {
        return mapper.toUserInfo(authUtil.getLoggedInUser());
    }

    @Override
    public UserInfo getUserById(Long id) {
        User u = userRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("User not found"));
        return mapper.toUserInfo(u);
    }

    @Override
    public List<UserInfo> getManagersByCompany(Long companyId) {
        Long targetId = (companyId != null) ? companyId : authUtil.getLoggedInCompanyIdOrNull();
        if (targetId == null)
            return Collections.emptyList();
        authUtil.assertSameCompanyOrSuper(targetId);

        return userRepository.findActiveManagersByCompany(targetId).stream()
                .filter(u -> !isSuperAdmin(u))
                .map(mapper::toUserInfo)
                .collect(Collectors.toList());
    }

    @Override
    public void lockUser(Long userId) {
        User t = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (isSuperAdmin(t))
            throw new AccessDeniedException("Cannot lock Super Admin.");
        t.setLocked(true);
        userRepository.save(t);
    }

    @Override
    public void unlockUser(Long userId) {
        User t = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException("User not found"));
        t.setLocked(false);
        userRepository.save(t);
    }

    // --- Common Private Utilities ---

    private boolean isSuperAdmin(User user) {
        return user.getRoles().stream().anyMatch(r -> r.getName().equalsIgnoreCase("SUPER_ADMIN"));
    }

    private boolean isAssociate(User user) {
        return user.getRoles().stream().anyMatch(r -> r.getName().equalsIgnoreCase("ASSOCIATE"));
    }

    private void validateFormat(String fieldName, String value, String regex) {
        if (value != null && !value.isEmpty() && !value.matches(regex)) {
            throw new IllegalArgumentException("Invalid " + fieldName + " format.");
        }
    }

    private boolean hasChanged(String newValue, String oldValue) {
        return newValue != null && !newValue.isBlank() && !newValue.equals(oldValue);
    }

    // --- Inner Class for Search Context ---
    private record SearchParams(Long companyId, Long currentUserId, Long managerRestrictionId,
            String status, String searchTerm, String targetRole, List<String> excludeRoles) {
    }

    // --- Missing Methods from Interface Implementation (Boilerplate) ---
    @Override
    public void changeUserRole(Long userId, String roleName) {
        User t = userRepository.findById(userId).orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (isSuperAdmin(t))
            throw new AccessDeniedException("Cannot modify Super Admin.");
        updateUserRole(t, roleName);
        userRepository.save(t);
    }

    @Override
    public List<UserInfo> getAssociates() {
        Long cid = authUtil.getLoggedInCompanyIdOrNull();
        if (cid == null)
            return Collections.emptyList();
        return userRepository.findByCompanyIdAndRoles_NameAndActiveTrue(cid, "ASSOCIATE").stream()
                .map(mapper::toUserInfo).collect(Collectors.toList());
    }

    @Override
    public List<UserInfo> getAllUsersSystemWide() {
        if (!authUtil.hasRole("SUPER_ADMIN"))
            throw new AccessDeniedException("Denied.");
        return userRepository.findAllByActiveTrue().stream().map(mapper::toUserInfo).collect(Collectors.toList());
    }

    @Override
    public List<UserInfo> getAssociatesByManager(Long managerId) {
        Long target = (managerId == null) ? authUtil.getLoggedInUser().getId() : managerId;
        return userRepository.findAllByManagerIdAndActiveTrue(target).stream().map(mapper::toUserInfo)
                .collect(Collectors.toList());
    }

    @Override
    public List<UserInfo> getManagersWithActiveProperties(Long companyId) {
        Long target = (companyId != null) ? companyId : authUtil.getLoggedInCompanyIdOrNull();
        if (target == null)
            return Collections.emptyList();
        return userRepository.findManagersWithActiveProperties(target).stream().filter(u -> !isSuperAdmin(u))
                .map(mapper::toUserInfo).collect(Collectors.toList());
    }
}