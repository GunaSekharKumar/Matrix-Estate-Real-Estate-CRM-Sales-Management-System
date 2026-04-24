package com.latticematrix.matrixestate.business.impl;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.latticematrix.matrixestate.business.CompanyBusiness;
import com.latticematrix.matrixestate.entity.Company;
import com.latticematrix.matrixestate.model.CompanyInfo;
import com.latticematrix.matrixestate.model.PaginationRequest;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.repository.CompanyRepository;
import com.latticematrix.matrixestate.util.AuthUtil;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Core Business Logic for Company (Tenant) Management.
 * Handles creation, updates, cascading status changes, and optimized retrieval.
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class CompanyBusinessImpl implements CompanyBusiness {

    private final CompanyRepository companyRepository;
    private final DtoMapper mapper;
    private final EmailService emailService;
    private final AuthUtil authUtil;

    // --- CONSTANTS ---
    // Indian GST: 2 digits + 5 chars + 4 digits + 1 char + 1 char + Z + 1 char
    private static final String GST_REGEX = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$";
    // Indian Phone: Starts with 6-9, followed by 9 digits
    private static final String PHONE_REGEX = "^[6-9]\\d{9}$";
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

    // =================================================================================
    // 1. CREATE OPERATIONS
    // =================================================================================

    @Override
    public CompanyInfo createCompany(CompanyInfo info) {
        // 1. Security Check
        if (!authUtil.hasRole("SUPER_ADMIN")) {
            throw new AccessDeniedException("Only SUPER_ADMIN can create companies.");
        }

        log.info("Creating new company: '{}'", info.getCompanyName());

        // 2. Input Sanitization
        String cleanName = info.getCompanyName().trim();
        String cleanEmail = info.getEmail().trim();
        String cleanGst = info.getGstNumber().trim().toUpperCase();
        String cleanPhone = info.getPhone().trim();

        // 3. Validation & Duplication Checks
        validateFormats(cleanGst, cleanPhone, cleanEmail);
        checkDuplicatesForCreate(cleanName, cleanGst, cleanEmail, cleanPhone);

        // 4. Build & Save
        Company company = Company.builder()
                .companyName(cleanName)
                .email(cleanEmail)
                .gstNumber(cleanGst)
                .address(info.getAddress())
                .phone(cleanPhone)
                .active(true) // Default to Active
                .build();

        Company saved = companyRepository.save(company);

        // 5. Notification (Async or Safe)
        sendRegistrationEmailSafe(saved);

        return mapper.toCompanyInfo(saved);
    }

    // =================================================================================
    // 2. UPDATE OPERATIONS
    // =================================================================================

    @Override
    public CompanyInfo updateCompany(Long id, CompanyInfo info) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Company not found with ID: " + id));

        authUtil.assertSameCompanyOrSuper(company.getId());

        boolean emailChanged = false;

        // --- NAME UPDATE ---
        if (hasChanged(info.getCompanyName(), company.getCompanyName())) {
            String newName = info.getCompanyName().trim();
            if (companyRepository.existsByCompanyNameIgnoreCaseAndIdNot(newName, id)) {
                throw new IllegalArgumentException("Company Name '" + newName + "' is already taken.");
            }
            company.setCompanyName(newName);
        }

        // --- GST UPDATE ---
        if (hasChanged(info.getGstNumber(), company.getGstNumber())) {
            String newGst = info.getGstNumber().trim().toUpperCase();
            validateFormat("GST Number", newGst, GST_REGEX);
            if (companyRepository.existsByGstNumberIgnoreCaseAndIdNot(newGst, id)) {
                throw new IllegalArgumentException("GST Number '" + newGst + "' is already registered.");
            }
            company.setGstNumber(newGst);
        }

        // --- PHONE UPDATE ---
        if (hasChanged(info.getPhone(), company.getPhone())) {
            String newPhone = info.getPhone().trim();
            validateFormat("Phone Number", newPhone, PHONE_REGEX);
            if (companyRepository.existsByPhoneAndIdNot(newPhone, id)) {
                throw new IllegalArgumentException("Phone Number '" + newPhone + "' is already registered.");
            }
            company.setPhone(newPhone);
        }

        // --- EMAIL UPDATE ---
        if (hasChanged(info.getEmail(), company.getEmail())) {
            String newEmail = info.getEmail().trim();
            validateFormat("Email", newEmail, EMAIL_REGEX);
            if (companyRepository.existsByEmailIgnoreCaseAndIdNot(newEmail, id)) {
                throw new IllegalArgumentException("Email '" + newEmail + "' is already registered.");
            }
            company.setEmail(newEmail);
            emailChanged = true;
        }

        // --- ADDRESS UPDATE ---
        if (info.getAddress() != null && !info.getAddress().isBlank()) {
            company.setAddress(info.getAddress().trim());
        }

        Company updated = companyRepository.save(company);

        if (emailChanged) {
            sendRegistrationEmailSafe(updated);
        }

        return mapper.toCompanyInfo(updated);
    }

    // =================================================================================
    // 3. STATUS MANAGEMENT (CASCADING)
    // =================================================================================

    @Override
    public void manageCompanyStatus(Long id, String action) {
        if (!authUtil.hasRole("SUPER_ADMIN")) {
            throw new AccessDeniedException("Only SUPER_ADMIN can manage company status.");
        }

        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Company not found"));

        String cleanAction = (action == null || action.isBlank()) ? "DEACTIVATE" : action.toUpperCase();

        if ("ACTIVATE".equals(cleanAction)) {
            company.setActive(true);
            log.info("Activated Company: {}", company.getCompanyName());
        } else if ("DEACTIVATE".equals(cleanAction)) {
            performCascadingDeactivation(company);
            log.info("Deactivated Company: {} and all its dependencies.", company.getCompanyName());
        } else {
            throw new IllegalArgumentException("Invalid status action. Use ACTIVATE or DEACTIVATE.");
        }

        companyRepository.save(company);
    }

    /**
     * Safely deactivates all related entities (Users, Properties, Units)
     * to prevent data inconsistency when a company is suspended.
     */
    private void performCascadingDeactivation(Company company) {
        company.setActive(false);

        // Disable Users
        if (company.getUsers() != null) {
            company.getUsers().forEach(u -> u.setActive(false));
        }

        // Disable Properties & Units
        if (company.getProperties() != null) {
            company.getProperties().forEach(p -> {
                p.setActive(false);
                if (p.getUnits() != null)
                    p.getUnits().forEach(u -> u.setActive(false));
            });
        }
    }

    // =================================================================================
    // 4. READ OPERATIONS (OPTIMIZED & PAGINATED)
    // =================================================================================

    @Override
    public Page<CompanyInfo> getAllCompanies(String status, String searchTerm, String phone, int page, int size) {

        // 1. Create Pageable (Default Sort: ID Descending)
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));

        // 2. Determine Search Scope
        if (authUtil.hasRole("SUPER_ADMIN")) {
            // Super Admin searches everything via the Repository
            return companyRepository.searchCompanies(status, searchTerm, phone, pageable)
                    .map(mapper::toCompanyInfo);
        } else {
            // Company Admin/Users: RESTRICTED to their own company
            // We return their own company record as a single-page result if it matches
            // filters.

            CompanyInfo myCompany = getSelfCompany();

            // Local Filter Logic
            boolean matches = true;
            if (status != null && "ACTIVE".equals(status) && !myCompany.getActive())
                matches = false;
            if (status != null && "INACTIVE".equals(status) && myCompany.getActive())
                matches = false;

            // Search Term Logic (Optional: Filter own record if search term doesn't match)
            if (searchTerm != null && !searchTerm.isBlank()) {
                String term = searchTerm.toLowerCase();
                boolean nameMatch = myCompany.getCompanyName().toLowerCase().contains(term);
                boolean emailMatch = myCompany.getEmail().toLowerCase().contains(term);
                if (!nameMatch && !emailMatch)
                    matches = false;
            }

            if (!matches) {
                return Page.empty(pageable);
            }
            return new org.springframework.data.domain.PageImpl<>(List.of(myCompany), pageable, 1);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyInfo> listCompanies(PaginationRequest req) {
        // Deprecated or alternative view
        if (authUtil.hasRole("SUPER_ADMIN")) {
            Pageable pageable = PageRequest.of(req.getPage(), req.getSize(),
                    Sort.by(Sort.Direction.fromString(req.getDirection()), req.getSortBy()));

            return companyRepository.searchCompanies(null, null, null, pageable)
                    .map(mapper::toCompanyInfo)
                    .getContent();
        }
        return List.of(getSelfCompany());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyInfo> listCompanies() {
        if (authUtil.hasRole("SUPER_ADMIN")) {
            // Fetch all for dropdowns (limit to reasonable number)
            return companyRepository.searchCompanies("ACTIVE", null, null, Pageable.unpaged())
                    .stream()
                    .map(mapper::toCompanyInfo)
                    .collect(Collectors.toList());
        }
        return List.of(getSelfCompany());
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyInfo getCompanyById(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Company not found"));
        authUtil.assertSameCompanyOrSuper(company.getId());
        return mapper.toCompanyInfo(company);
    }

    @Override
    public boolean existsByCompanyName(String companyName) {
        if (!authUtil.hasRole("SUPER_ADMIN"))
            throw new AccessDeniedException("Unauthorized.");
        return companyRepository.existsByCompanyNameIgnoreCase(companyName);
    }

    // =================================================================================
    // 5. HELPER METHODS (INTERNAL)
    // =================================================================================

    private CompanyInfo getSelfCompany() {
        Long myCompanyId = authUtil.getLoggedInCompanyIdOrNull();
        if (myCompanyId == null)
            throw new AccessDeniedException("No Company Association.");

        return companyRepository.findById(myCompanyId)
                .map(mapper::toCompanyInfo)
                .orElseThrow(() -> new EntityNotFoundException("Company record not found."));
    }

    private void validateFormats(String gst, String phone, String email) {
        validateFormat("GST Number", gst, GST_REGEX);
        validateFormat("Phone Number", phone, PHONE_REGEX);
        validateFormat("Email", email, EMAIL_REGEX);
    }

    private void validateFormat(String fieldName, String value, String regex) {
        if (value == null || !Pattern.matches(regex, value)) {
            throw new IllegalArgumentException("Invalid format for " + fieldName + ".");
        }
    }

    private void checkDuplicatesForCreate(String name, String gst, String email, String phone) {
        if (companyRepository.existsByCompanyNameIgnoreCase(name))
            throw new IllegalArgumentException("Company Name '" + name + "' already exists.");
        if (companyRepository.existsByGstNumberIgnoreCase(gst))
            throw new IllegalArgumentException("GST Number '" + gst + "' is already registered.");
        if (companyRepository.existsByEmailIgnoreCase(email))
            throw new IllegalArgumentException("Email '" + email + "' is already registered.");
        if (companyRepository.existsByPhone(phone))
            throw new IllegalArgumentException("Phone '" + phone + "' is already registered.");
    }

    private boolean hasChanged(String newValue, String currentValue) {
        return newValue != null && !newValue.isBlank() && !newValue.trim().equalsIgnoreCase(currentValue);
    }

    private void sendRegistrationEmailSafe(Company company) {
        try {
            emailService.sendCompanyRegistrationEmail(company.getEmail(), company.getCompanyName());
        } catch (Exception e) {
            log.warn("Failed to send email to {}: {}", company.getEmail(), e.getMessage());
        }
    }
}