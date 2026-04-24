package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.Lead;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeadRepository extends JpaRepository<Lead, Long> {

    // =========================================================================
    // 1. CROSS-FIELD VALIDATION (Counts are already efficient)
    // =========================================================================

    @Query("SELECT COUNT(l) FROM Lead l WHERE l.company.id = :companyId AND " +
            "(l.phone = :number OR l.alternatePhone = :number)")
    long countPhoneUsage(@Param("companyId") Long companyId, @Param("number") String number);

    @Query("SELECT COUNT(l) FROM Lead l WHERE l.company.id = :companyId AND l.id != :excludeId AND " +
            "(l.phone = :number OR l.alternatePhone = :number)")
    long countPhoneUsageExcludingLead(@Param("companyId") Long companyId, @Param("number") String number, @Param("excludeId") Long excludeId);


    /**
     * Logic checks 'lead.getAssignee().isActive()', so we must fetch the Assignee eagerly.
     */
    @EntityGraph(attributePaths = {"assignee", "company"})
    @Query("SELECT l FROM Lead l WHERE l.company.id = :companyId AND (" +
            "l.phone = :phone OR " +
            "(l.email IS NOT NULL AND l.email != '' AND l.email = :email) OR " +
            "(l.aadhar IS NOT NULL AND l.aadhar != '' AND l.aadhar = :aadhar)) " +
            "ORDER BY l.createdAt DESC")
    List<Lead> findDuplicateLeads(
            @Param("companyId") Long companyId,
            @Param("phone") String phone,
            @Param("email") String email,
            @Param("aadhar") String aadhar
    );


    @EntityGraph(attributePaths = {"property", "unit", "assignee", "company"})
    @Query("SELECT l FROM Lead l WHERE " +
            "(:companyId IS NULL OR l.company.id = :companyId) AND " +
            "(:status IS NULL OR l.status = :status) AND " +
            "(:assigneeId IS NULL OR l.assignee.id = :assigneeId) AND " +
            "(:unitNumber IS NULL OR (l.unit IS NOT NULL AND l.unit.unitNumber LIKE %:unitNumber%)) AND " +
            "(:phoneOrName IS NULL OR (" +
            "   LOWER(l.leadName) LIKE LOWER(CONCAT('%', :phoneOrName, '%')) OR " +
            "   l.phone LIKE CONCAT('%', :phoneOrName, '%') OR " +
            "   l.email LIKE CONCAT('%', :phoneOrName, '%')" +
            ")) AND " +
            "(:allowedPropertyIds IS NULL OR l.property.id IN :allowedPropertyIds)")
    Page<Lead> searchLeads(
            @Param("companyId") Long companyId,
            @Param("status") String status,
            @Param("assigneeId") Long assigneeId,
            @Param("unitNumber") String unitNumber,
            @Param("phoneOrName") String phoneOrName,
            @Param("allowedPropertyIds") List<Long> allowedPropertyIds,
            Pageable pageable
    );

    // =========================================================================
    // 4. METRICS & HELPERS
    // =========================================================================


    @Override
    @EntityGraph(attributePaths = {"property", "unit", "assignee", "company", "interestedProperties", "interestedUnits"})
    Optional<Lead> findById(Long id);

    @Query("SELECT l.unit.id, COUNT(l) FROM Lead l " +
            "WHERE l.property.id = :propertyId " +
            "AND l.unit IS NOT NULL " +
            "GROUP BY l.unit.id")
    List<Object[]> countLeadsByPropertyIdGroupedByUnit(@Param("propertyId") Long propertyId);

    long countByCompanyId(Long companyId);

    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByAadhar(String aadhar);
    boolean existsByAadharAndIdNot(String aadhar, Long id);

    @EntityGraph(attributePaths = {"assignee"})
    List<Lead> findByUnitIdAndIdNot(Long unitId, Long winnerLeadId);

    @Query("SELECT l.unit.id, COUNT(l) FROM Lead l WHERE l.unit.id IN :unitIds AND l.status NOT IN ('WON', 'LOST') GROUP BY l.unit.id")
    List<Object[]> countActiveLeadsByUnitIds(@Param("unitIds") List<Long> unitIds);
    @Query(value = """
        SELECT combined.u_id, COUNT(combined.l_id)
        FROM (
            -- Source 1: Primary Unit Assignment
            SELECT l.unit_id AS u_id, l.id AS l_id
            FROM leads l
            WHERE l.unit_id IN :unitIds 
            AND l.status NOT IN ('WON', 'LOST', 'BOOKED')
            
            UNION -- UNION automatically removes duplicates if a lead is in both
            
            -- Source 2: Many-to-Many Interest List
            SELECT lui.unit_id AS u_id, l.id AS l_id
            FROM lead_unit_interests lui
            JOIN leads l ON l.id = lui.lead_id
            WHERE lui.unit_id IN :unitIds 
            AND l.status NOT IN ('WON', 'LOST', 'BOOKED')
        ) AS combined
        GROUP BY combined.u_id
    """, nativeQuery = true)
    List<Object[]> countTotalActiveInterests(@Param("unitIds") List<Long> unitIds);

    @Query("SELECT COUNT(l) FROM Lead l WHERE l.assignee.id = :assigneeId AND l.status NOT IN ('WON', 'LOST', 'BOOKED')")
    long countActiveLeads(@Param("assigneeId") Long assigneeId);

    @Query("SELECT DISTINCT l FROM Lead l " +
            "LEFT JOIN l.interestedUnits iu " +
            "WHERE (l.unit.id = :unitId OR iu.id = :unitId) " +
            "AND l.id != :winnerId")
    List<Lead> findLeadsInterestedInUnit(@Param("unitId") Long unitId, @Param("winnerId") Long winnerId);
}