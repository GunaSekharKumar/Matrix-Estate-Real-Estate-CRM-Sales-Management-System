package com.latticematrix.matrixestate.business.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.latticematrix.matrixestate.business.LeadBusiness;
import com.latticematrix.matrixestate.entity.Company;
import com.latticematrix.matrixestate.entity.Lead;
import com.latticematrix.matrixestate.entity.Property;
import com.latticematrix.matrixestate.entity.Unit;
import com.latticematrix.matrixestate.entity.User;
import com.latticematrix.matrixestate.model.LeadInfo;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.repository.CompanyRepository;
import com.latticematrix.matrixestate.repository.LeadRepository;
import com.latticematrix.matrixestate.repository.PropertyRepository;
import com.latticematrix.matrixestate.repository.UnitRepository;
import com.latticematrix.matrixestate.repository.UserRepository;
import com.latticematrix.matrixestate.util.AuthUtil;
import com.latticematrix.matrixestate.util.AwsS3Util;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Core Business Logic for Lead Management.
 * <p>
 * Handles the lifecycle of a Lead (Create, Update, Search) with strict
 * Role-Based Access Control (RBAC) and Tenant Isolation.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class LeadBusinessImpl implements LeadBusiness {

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final UnitRepository unitRepository;
    private final CompanyRepository companyRepository;
    private final DtoMapper mapper;
    private final AuthUtil authUtil;
    private final AwsS3Util awsS3Util;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    // --- OPTIMIZATION: STATIC PATTERNS & FORMATTERS ---
    // Compiled once at startup to save CPU during validation
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    private static final Pattern AADHAR_PATTERN = Pattern.compile("^[0-9]{12}$");
    private static final DateTimeFormatter NOTE_TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // =========================================================================
    // 1. CREATE OPERATIONS
    // =========================================================================

    @Override
    public LeadInfo createLead(LeadInfo info) {
        User loggedIn = authUtil.getLoggedInUser();
        Company contextCompany = resolveContextCompany(loggedIn, info);

        log.info("Initiating Lead Creation | Name: {} | Phone: {} | Tenant: {}",
                info.getLeadName(), info.getPhone(), contextCompany.getCompanyName());

        validateLeadInputs(info);
        checkStrictUniqueness(info, contextCompany.getId());
        User forcedAssignee = resolveReturningCustomer(info, contextCompany.getId());
        boolean isReturning = (forcedAssignee != null);
        if (!isReturning) {
            if (leadRepository.countPhoneUsage(contextCompany.getId(), info.getPhone()) > 0) {
                throw new IllegalArgumentException("Phone number '" + info.getPhone() + "' is already in use.");
            }
        }

        User finalAssignee = resolveAssignee(loggedIn, info.getAssigneeId(), forcedAssignee, contextCompany.getId());

        Lead lead = buildLeadEntity(info, finalAssignee, loggedIn, contextCompany);
        return mapper.toLeadInfo(leadRepository.save(lead));
    }

    // =========================================================================
    // 2. UPDATE OPERATIONS
    // =========================================================================

    @Override
    public LeadInfo updateLead(Long id, LeadInfo info) {
        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lead not found"));

        authUtil.checkLeadUpdatePermissions(lead);

        // 1. Sanitize & Validate
        sanitizeInputs(info);

        // 2. Conflict Detection
        checkUpdateConflicts(lead, info);

        // 3. Apply Changes
        applyLeadUpdates(lead, info);

        return mapper.toLeadInfo(leadRepository.save(lead));
    }

    // =========================================================================
    // 3. MAIN SEARCH (OPTIMIZED READS)
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadInfo> getAllLeads(Long filterCompanyId, String status, Long assigneeId, String unitNumber,
            String search, int page, int size) {
        User loggedIn = authUtil.getLoggedInUser();
        String role = authUtil.getLoggedInRole();
        Long companyId;

        if ("SUPER_ADMIN".equals(role)) {
            companyId = filterCompanyId;
        } else {
            companyId = loggedIn.getCompany().getId();
        }

        List<Long> allowedPropertyIds = null;

        if (role.contains("ADMIN") || role.contains("SUPER_ADMIN")) {
        } else if (role.contains("MANAGER")) {
            List<Long> managerPropertyIds = propertyRepository.findIdsByManagerId(loggedIn.getId());
            if (managerPropertyIds != null && !managerPropertyIds.isEmpty()) {
                allowedPropertyIds = managerPropertyIds;
            } else {
                assigneeId = loggedIn.getId();
            }
        } else {
            assigneeId = loggedIn.getId();
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        return leadRepository.searchLeads(
                companyId, status, assigneeId, unitNumber, search, allowedPropertyIds, pageable)
                .map(mapper::toLeadInfo);
    }

    // =========================================================================
    // 4. USER-SCOPED RETRIEVAL
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public Page<LeadInfo> getLeadsByUser(Long userId, String status, String unitNumber, String search, int page,
            int size) {
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        User loggedIn = authUtil.getLoggedInUser();
        String loggedInRole = authUtil.getLoggedInRole();

        if (!"SUPER_ADMIN".equals(loggedInRole)
                && !targetUser.getCompany().getId().equals(loggedIn.getCompany().getId())) {
            throw new AccessDeniedException("Cannot view leads of a user from a different company.");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Long companyId = targetUser.getCompany().getId();

        if (hasRole(targetUser, "ADMIN", "SUPER_ADMIN")) {
            return leadRepository.searchLeads(companyId, status, null, unitNumber, search, null, pageable)
                    .map(mapper::toLeadInfo);
        }

        if (hasRole(targetUser, "MANAGER")) {
            List<Long> propertyIds = propertyRepository.findIdsByManagerId(userId);
            if (propertyIds != null && !propertyIds.isEmpty()) {
                return leadRepository.searchLeads(companyId, status, null, unitNumber, search, propertyIds, pageable)
                        .map(mapper::toLeadInfo);
            }
        }

        return leadRepository.searchLeads(companyId, status, userId, unitNumber, search, null, pageable)
                .map(mapper::toLeadInfo);
    }

    // =========================================================================
    // 5. BOOKING & CONVERSION
    // =========================================================================

    @Override
    @Transactional
    public void confirmBooking(Long leadId, Long unitId) {
        log.info("Processing Booking: Lead {} -> Unit {}", leadId, unitId);

        // 1. Fetch Entities
        Lead winner = leadRepository.findById(leadId)
                .orElseThrow(() -> new EntityNotFoundException("Lead not found"));

        Unit unit = unitRepository.findById(unitId)
                .orElseThrow(() -> new EntityNotFoundException("Unit not found"));

        // 2. Validate Permissions
        authUtil.checkLeadUpdatePermissions(winner);

        // 3. Validate Availability
        if (!"AVAILABLE".equalsIgnoreCase(unit.getStatus())) {
            throw new IllegalStateException("Unit is already " + unit.getStatus());
        }

        // 4. BOOK THE UNIT
        unit.setStatus("BOOKED");
        unit.setBookingDate(LocalDateTime.now());
        unit.setBookedBy(winner); // Linking unit to lead
        unitRepository.save(unit);

        // 5. CONVERT THE LEAD (Customer Update)
        winner.setStatus("WON");
        winner.setIsConverted(true);
        winner.setConversionDate(LocalDateTime.now());

        // Add System Note
        String successNote = String.format("[System] BOOKING CONFIRMED: Unit %s (Block %s)",
                unit.getUnitNumber(), unit.getBlockName() != null ? unit.getBlockName() : "N/A");
        appendNote(winner, successNote);

        leadRepository.save(winner);

        // 6. CLEANUP (Notify/Unlink competing leads)
        handleLosingLeads(unit, winner.getId());
    }

    /**
     * Helper to handle other leads who were interested in the sold unit.
     */
    /**
     * Helper to handle other leads who were interested in the sold unit.
     * MODIFIED: We now KEEP the link so these leads serve as a "Backup/Waitlist".
     */
    private void handleLosingLeads(Unit unit, Long winnerId) {
        List<Lead> losers = leadRepository.findLeadsInterestedInUnit(unit.getId(), winnerId);

        if (losers.isEmpty()) {
            log.info("No backup leads found for unit {}", unit.getUnitNumber());
            return;
        }

        String systemNote = String.format(
                "[System] WAITLIST ALERT: Unit %s has been BOOKED by another customer. " +
                        "This lead is now in backup status.",
                unit.getUnitNumber());

        for (Lead loser : losers) {
            log.info("Marking Lead {} as backup for Unit {}", loser.getId(), unit.getUnitNumber());

            appendNote(loser, systemNote);
        }

        leadRepository.saveAll(losers);
    }

    // =========================================================================
    // 6. UTILITY METHODS (GET, DELETE, COUNT)
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public LeadInfo getLead(Long id) {
        Lead lead = leadRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Lead not found"));
        authUtil.checkLeadReadPermissions(lead);
        return mapper.toLeadInfo(lead);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeadInfo> getLeadsForScope(Long companyId, int page, int size) {
        Long targetId = (companyId != null) ? companyId : authUtil.getLoggedInCompanyIdOrNull();
        return getAllLeads(targetId, null, null, null, null, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeadInfo> getLeadsByCompany(Long companyId, int page, int size) {
        if (companyId == null)
            return Page.empty();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return leadRepository.searchLeads(companyId, null, null, null, null, null, pageable)
                .map(mapper::toLeadInfo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLead(Long id) {
        log.info("Request to delete Lead ID: {}", id);
        Lead lead = leadRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Lead not found"));
        authUtil.assertSameCompanyOrSuper(lead.getCompany().getId());
        leadRepository.deleteById(id);
    }

    @Override
    public long getCompanyLeadCount() {
        Long currentCompanyId = authUtil.getLoggedInCompanyIdOrNull();
        if (currentCompanyId == null)
            return leadRepository.count();
        return leadRepository.countByCompanyId(currentCompanyId);
    }

    // =========================================================================
    // 7. INTERNAL HELPER LOGIC
    // =========================================================================

    private void validateLeadInputs(LeadInfo info) {
        sanitizeInputs(info);
        if (info.getAlternatePhone() != null && info.getPhone().equals(info.getAlternatePhone())) {
            throw new IllegalArgumentException("Primary Phone and Alternate Phone cannot be the same.");
        }
    }

    private void sanitizeInputs(LeadInfo info) {
        if (info.getPhone() != null)
            info.setPhone(info.getPhone().trim());
        if (info.getAlternatePhone() != null)
            info.setAlternatePhone(info.getAlternatePhone().trim());
        if (info.getEmail() != null)
            info.setEmail(info.getEmail().trim());
        if (info.getAadhar() != null)
            info.setAadhar(info.getAadhar().trim());

        validateFormat("Phone", info.getPhone(), PHONE_PATTERN);
        validateFormat("Alternate Phone", info.getAlternatePhone(), PHONE_PATTERN);
        validateFormat("Email", info.getEmail(), EMAIL_PATTERN);
        validateFormat("Aadhar", info.getAadhar(), AADHAR_PATTERN);
    }

    private void validateFormat(String field, String value, Pattern pattern) {
        if (value != null && !value.isEmpty() && !pattern.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid format for " + field + ".");
        }
    }

    // private void checkGlobalUniqueness(LeadInfo info, Long companyId) {
    // if (info.getEmail() != null && leadRepository.existsByEmail(info.getEmail()))
    // {
    // throw new IllegalArgumentException("Email '" + info.getEmail() + "' is
    // already in use.");
    // }
    // if (info.getAadhar() != null &&
    // leadRepository.existsByAadhar(info.getAadhar())) {
    // throw new IllegalArgumentException("Aadhar '" + info.getAadhar() + "' is
    // already in use.");
    // }
    // }

    private User resolveReturningCustomer(LeadInfo info, Long companyId) {
        List<Lead> existingLeads = leadRepository.findDuplicateLeads(
                companyId, info.getPhone(), info.getEmail(), info.getAadhar());

        if (!existingLeads.isEmpty()) {
            Lead previousLead = existingLeads.get(0);
            User originalOwner = previousLead.getAssignee();

            if (originalOwner != null && originalOwner.isActive()) {
                log.info("Returning Customer Detected! Re-assigning to original owner: {}", originalOwner.getEmail());
                String returnNote = " [System: Returning Customer. Assigned to original owner.]";
                info.setNotes((info.getNotes() != null ? info.getNotes() : "") + returnNote);
                return originalOwner;
            }
        }
        return null;
    }

    // private void checkPhoneUniqueness(LeadInfo info, Long companyId) {
    // if (leadRepository.countPhoneUsage(companyId, info.getPhone()) > 0) {
    // throw new IllegalArgumentException("Phone number '" + info.getPhone() + "' is
    // already in use.");
    // }
    // if (info.getAlternatePhone() != null
    // && leadRepository.countPhoneUsage(companyId, info.getAlternatePhone()) > 0) {
    // throw new IllegalArgumentException("Alternate Phone '" +
    // info.getAlternatePhone() + "' is already in use.");
    // }
    // }

    private void checkStrictUniqueness(LeadInfo info, Long companyId) {
        if (info.getAadhar() != null && leadRepository.existsByAadhar(info.getAadhar())) {
            throw new IllegalArgumentException("Aadhar '" + info.getAadhar() + "' is already in use.");
        }

        if (info.getAlternatePhone() != null
                && leadRepository.countPhoneUsage(companyId, info.getAlternatePhone()) > 0) {
            throw new IllegalArgumentException("Alternate Phone '" + info.getAlternatePhone() + "' is already in use.");
        }

        if (info.getEmail() != null && leadRepository.existsByEmail(info.getEmail())) {
            throw new IllegalArgumentException("Email '" + info.getEmail() + "' is already in use.");
        }
    }

    private void checkUpdateConflicts(Lead lead, LeadInfo info) {
        Long companyId = lead.getCompany().getId();
        Long leadId = lead.getId();

        String p1 = (info.getPhone() != null) ? info.getPhone() : lead.getPhone();
        String p2 = (info.getAlternatePhone() != null) ? info.getAlternatePhone() : lead.getAlternatePhone();
        if (p2 != null && p1.equals(p2)) {
            throw new IllegalArgumentException("Primary and Alternate phones cannot be same.");
        }

        if (hasChanged(info.getPhone(), lead.getPhone()) &&
                leadRepository.countPhoneUsageExcludingLead(companyId, info.getPhone(), leadId) > 0) {
            throw new IllegalArgumentException("Phone '" + info.getPhone() + "' is already in use.");
        }

        if (hasChanged(info.getAlternatePhone(), lead.getAlternatePhone()) &&
                leadRepository.countPhoneUsageExcludingLead(companyId, info.getAlternatePhone(), leadId) > 0) {
            throw new IllegalArgumentException("Alternate Phone '" + info.getAlternatePhone() + "' is already in use.");
        }

        if (hasChanged(info.getEmail(), lead.getEmail()) &&
                leadRepository.existsByEmailAndIdNot(info.getEmail(), leadId)) {
            throw new IllegalArgumentException("Email '" + info.getEmail() + "' is already in use.");
        }

        if (hasChanged(info.getAadhar(), lead.getAadhar()) &&
                leadRepository.existsByAadharAndIdNot(info.getAadhar(), leadId)) {
            throw new IllegalArgumentException("Aadhar '" + info.getAadhar() + "' is already in use.");
        }
    }

    private User resolveAssignee(User creator, Long requestedAssigneeId, User forcedAssignee, Long companyId) {
        if (forcedAssignee != null)
            return forcedAssignee;

        if (requestedAssigneeId != null) {
            User target = userRepository.findById(requestedAssigneeId)
                    .orElseThrow(() -> new EntityNotFoundException("Assignee not found"));
            if (!target.getCompany().getId().equals(companyId)) {
                throw new IllegalArgumentException("Assignee belongs to a different company");
            }
            return target;
        }
        return creator;
    }

    private Lead buildLeadEntity(LeadInfo info, User assignee, User creator, Company company) {
        Property property = (info.getPropertyId() != null)
                ? propertyRepository.findById(info.getPropertyId()).orElse(null)
                : null;
        Unit unit = (info.getUnitId() != null) ? unitRepository.findById(info.getUnitId()).orElse(null) : null;

        Lead lead = Lead.builder()
                .leadName(info.getLeadName())
                .phone(info.getPhone())
                .alternatePhone(info.getAlternatePhone())
                .email(info.getEmail())
                .address(info.getAddress())
                .location(info.getLocation())
                .profession(info.getProfession())
                .referenceSource(info.getReferenceSource())
                .aadhar(info.getAadhar())
                .status(info.getStatus() != null ? info.getStatus() : "NEW")
                .notes(info.getNotes())
                .property(property)
                .unit(unit)
                .profileImage(info.getProfileImage())
                .assignee(assignee)
                .createdByUser(creator)
                .company(company)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        if (info.getInterestedPropertyIds() != null) {
            lead.setInterestedProperties(
                    new HashSet<>(propertyRepository.findAllById(info.getInterestedPropertyIds())));
        }
        if (info.getInterestedUnitIds() != null) {
            lead.setInterestedUnits(new HashSet<>(unitRepository.findAllById(info.getInterestedUnitIds())));
        }
        return lead;
    }

    private void applyLeadUpdates(Lead lead, LeadInfo info) {
        // Image Update
        if (hasChanged(info.getProfileImage(), lead.getProfileImage())) {
            if (lead.getProfileImage() != null)
                try {
                    awsS3Util.deleteFile(bucketName, lead.getProfileImage());
                } catch (Exception ignored) {
                }
            lead.setProfileImage(info.getProfileImage());
        }

        // Basic Fields
        if (info.getLeadName() != null)
            lead.setLeadName(info.getLeadName());
        if (info.getPhone() != null)
            lead.setPhone(info.getPhone());
        if (info.getAlternatePhone() != null)
            lead.setAlternatePhone(info.getAlternatePhone());
        if (info.getEmail() != null)
            lead.setEmail(info.getEmail());
        if (info.getLocation() != null)
            lead.setLocation(info.getLocation());
        if (info.getProfession() != null)
            lead.setProfession(info.getProfession());
        if (info.getReferenceSource() != null)
            lead.setReferenceSource(info.getReferenceSource());
        if (info.getAddress() != null)
            lead.setAddress(info.getAddress());
        if (info.getAadhar() != null)
            lead.setAadhar(info.getAadhar());
        if (info.getStatus() != null)
            lead.setStatus(info.getStatus());

        if (info.getNotes() != null && !info.getNotes().trim().isEmpty()) {
            appendNote(lead, info.getNotes().trim());
        }

        // Relation Updates
        if (info.getInterestedPropertyIds() != null) {
            lead.setInterestedProperties(
                    new HashSet<>(propertyRepository.findAllById(info.getInterestedPropertyIds())));
        }
        if (info.getInterestedUnitIds() != null) {
            lead.setInterestedUnits(new HashSet<>(unitRepository.findAllById(info.getInterestedUnitIds())));
        }
    }

    private void appendNote(Lead lead, String note) {
        String timestamp = LocalDateTime.now().format(NOTE_TIMESTAMP_FMT);
        StringBuilder sb = new StringBuilder();
        String oldNotes = lead.getNotes();

        if (oldNotes != null && !oldNotes.isEmpty()) {
            sb.append(oldNotes).append("\n");
        }
        sb.append("[").append(timestamp).append("] ").append(note);

        lead.setNotes(sb.toString());
    }

    private Company resolveContextCompany(User loggedIn, LeadInfo info) {
        if (!authUtil.hasRole("SUPER_ADMIN")) {
            return loggedIn.getCompany();
        }
        if (info.getCompanyId() != null) {
            return companyRepository.findById(info.getCompanyId())
                    .orElseThrow(() -> new EntityNotFoundException("Company not found: " + info.getCompanyId()));
        }
        throw new IllegalArgumentException("Super Admin must specify companyId to create a lead.");
    }

    private boolean hasChanged(String newValue, String oldValue) {
        return newValue != null && !newValue.equals(oldValue);
    }

    private boolean hasRole(User user, String... roles) {
        return user.getRoles().stream().anyMatch(r -> {
            for (String role : roles) {
                if (r.getName().contains(role))
                    return true;
            }
            return false;
        });
    }
}