package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {

    // =================================================================================
    // 1. EXISTENCE CHECKS (Optimized)
    // =================================================================================

    boolean existsByCompanyNameIgnoreCase(String companyName);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByGstNumberIgnoreCase(String gstNumber);

    boolean existsByPhone(String phone);

    // Update Checks (Exclude Self ID)
    boolean existsByCompanyNameIgnoreCaseAndIdNot(String companyName, Long id);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByGstNumberIgnoreCaseAndIdNot(String gstNumber, Long id);
    boolean existsByPhoneAndIdNot(String phone, Long id);

    // =================================================================================
    // 2. SEARCH & RETRIEVAL
    // =================================================================================

    Optional<Company> findByCompanyName(String companyName);

    /**
     * Dynamic Search Query:
     * Handles Status Filtering, Text Search (Name/Email), and GST search in one go.
     */
    @Query("SELECT c FROM Company c WHERE " +
            "(:status IS NULL OR (:status = 'ACTIVE' AND c.active = true) OR (:status = 'INACTIVE' AND c.active = false)) " +
            "AND (:searchTerm IS NULL OR " +
            "    (LOWER(c.companyName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "     LOWER(c.email) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "     c.gstNumber LIKE CONCAT('%', :searchTerm, '%'))) " +
            "AND (:phone IS NULL OR c.phone LIKE CONCAT('%', :phone, '%'))")
    Page<Company> searchCompanies(
            @Param("status") String status,
            @Param("searchTerm") String searchTerm,
            @Param("phone") String phone,
            Pageable pageable
    );
}