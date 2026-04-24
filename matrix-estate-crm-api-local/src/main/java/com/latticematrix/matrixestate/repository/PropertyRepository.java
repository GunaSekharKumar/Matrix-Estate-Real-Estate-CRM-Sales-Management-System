package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.Property;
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
public interface PropertyRepository extends JpaRepository<Property, Long> {

    // =========================================================================
    // 1. LISTS & DROPDOWNS
    // =========================================================================

    /**
     * Optimization: Added EntityGraph to fetch Type, City, and State eagerly.
     * Prevents N+1 queries when populating Property Dropdowns.
     */
    @EntityGraph(attributePaths = {"type", "city", "state"})
    List<Property> findAllByCompanyIdAndActiveTrue(Long companyId);

    @EntityGraph(attributePaths = {"type", "city", "state"})
    List<Property> findByManagersIdAndActiveTrue(Long managerId);

    @EntityGraph(attributePaths = {"type", "city", "state"})
    List<Property> findByAssignedAssociatesIdAndActiveTrue(Long associateId);

    /**
     * Used for bulk operations.
     */
    @EntityGraph(attributePaths = {"type"})
    List<Property> findAllByCompanyIdAndStatusNot(Long companyId, String status);


    // =========================================================================
    // 2. SECURITY & ID PROJECTIONS
    // =========================================================================

    @Query("SELECT p.id FROM Property p JOIN p.managers m WHERE m.id = :managerId")
    List<Long> findIdsByManagerId(@Param("managerId") Long managerId);

    @Query("SELECT p.id FROM Property p JOIN p.assignedAssociates a WHERE a.id = :associateId")
    List<Long> findIdsByAssociateId(@Param("associateId") Long associateId);

    @Query("SELECT p.id FROM Property p JOIN p.assignedAssociates a WHERE a.id = :associateId")
    List<Long> findIdsByAssignedAssociatesId(@Param("associateId") Long associateId); // Renamed parameter to match logic

    @Query("SELECT COUNT(p) > 0 FROM Property p " +
            "LEFT JOIN p.managers m " +
            "LEFT JOIN p.assignedAssociates a " +
            "WHERE p.id = :propertyId AND (m.id = :userId OR a.id = :userId)")
    boolean isAssignedToUser(@Param("propertyId") Long propertyId, @Param("userId") Long userId);


    // =========================================================================
    // 3. VALIDATION
    // =========================================================================

    Boolean existsByCompanyIdAndNameIgnoreCase(Long companyId, String name);

    Boolean existsByCompanyIdAndNameIgnoreCaseAndTypeId(Long companyId, String name, Long typeId);

    Boolean existsByCompanyIdAndNameIgnoreCaseAndIdNot(Long companyId, String name, Long id);

    Boolean existsByCompanyIdAndNameIgnoreCaseAndTypeIdAndIdNot(Long companyId, String name, Long typeId, Long id);


    // =========================================================================
    // 4. SEARCH & STANDARD RETRIEVAL
    // =========================================================================

    @EntityGraph(attributePaths = {"type", "city", "state"})
    List<Property> findAllByCompanyId(Long companyId);

    @EntityGraph(attributePaths = {"type", "city", "state"})
    List<Property> findByManagersId(Long managerId);

    @Override
    @EntityGraph(attributePaths = {"managers", "assignedAssociates", "type", "city", "state", "company"})
    Optional<Property> findById(Long id);

    @EntityGraph(attributePaths = {"managers", "type", "city", "state"})
    Optional<Property> findByCompanyIdAndId(Long companyId, Long propertyId);

    // MAIN SEARCH GRID
    @Query("SELECT p FROM Property p WHERE " +
            "(:companyId IS NULL OR p.company.id = :companyId) AND " +
            "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
            "(:type IS NULL OR LOWER(p.type.name) LIKE LOWER(CONCAT('%', :type, '%'))) AND " +
            "(:state IS NULL OR LOWER(p.state.name) LIKE LOWER(CONCAT('%', :state, '%'))) AND " +
            "(:city IS NULL OR LOWER(p.city.name) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
            "(:active IS NULL OR p.active = :active)")
    @EntityGraph(attributePaths = {"type", "city", "state", "company"})
    Page<Property> searchProperties(
            @Param("companyId") Long companyId,
            @Param("name") String name,
            @Param("type") String type,
            @Param("state") String state,
            @Param("city") String city,
            @Param("active") Boolean active,
            Pageable pageable
    );
}