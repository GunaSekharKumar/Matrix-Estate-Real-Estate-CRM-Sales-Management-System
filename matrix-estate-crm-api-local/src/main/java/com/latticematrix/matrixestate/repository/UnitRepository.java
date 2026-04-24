package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.Unit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UnitRepository extends JpaRepository<Unit, Long> {

    // =========================================================================
    // 1. DUPLICATE CHECKS
    // =========================================================================

    boolean existsByBlockIdAndUnitNumberIgnoreCase(Long blockId, String unitNumber);

    boolean existsByPropertyIdAndUnitNumberIgnoreCase(Long propertyId, String unitNumber);

    boolean existsByBlockIdAndUnitNumberIgnoreCaseAndIdNot(Long blockId, String unitNumber, Long id);

    boolean existsByPropertyIdAndUnitNumberIgnoreCaseAndIdNot(Long propertyId, String unitNumber, Long id);


    @Query("SELECT u FROM Unit u " +
            "WHERE (:companyId IS NULL OR u.company.id = :companyId) " +
            "AND (:propertyId IS NULL OR u.property.id = :propertyId) " +
            "AND (:status IS NULL OR u.status = :status) " +
            "AND (:unitNumber IS NULL OR LOWER(u.unitNumber) LIKE LOWER(CONCAT('%', :unitNumber, '%'))) " +
            "AND (:active IS NULL OR u.active = :active) " +
            "AND (:restrictAccess = false OR u.property.id IN :allowedIds)")
    Page<Unit> searchUnits(
            @Param("companyId") Long companyId,
            @Param("propertyId") Long propertyId,
            @Param("status") String status,
            @Param("unitNumber") String unitNumber,
            @Param("active") Boolean active,
            @Param("restrictAccess") boolean restrictAccess,
            @Param("allowedIds") List<Long> allowedIds,
            Pageable pageable
    );

    @Query("SELECT u FROM Unit u " +
            "WHERE (:companyId IS NULL OR u.company.id = :companyId) " +
            "AND u.status IN ('BOOKED', 'SOLD') " +
            "AND u.bookingDate BETWEEN :startDate AND :endDate")
    List<Unit> findSoldUnitsInRange(
            @Param("companyId") Long companyId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // =========================================================================
    // VISUALIZATION & UTILS
    // =========================================================================

    @Query("SELECT u FROM Unit u LEFT JOIN u.block b WHERE u.property.id = :propertyId " +
            "ORDER BY b.name ASC, u.floorNumber ASC, LENGTH(u.unitNumber) ASC, u.unitNumber ASC")
    List<Unit> findAllByPropertyIdOrdered(@Param("propertyId") Long propertyId);

    // --- HELPER QUERIES FOR PERMISSIONS ---

    @Query("SELECT p.id FROM Property p JOIN p.managers m WHERE m.id = :userId")
    List<Long> findIdsByManagerId(@Param("userId") Long userId);

    @Query("SELECT p.id FROM Property p JOIN p.assignedAssociates a WHERE a.id = :userId")
    List<Long> findIdsByAssociateId(@Param("userId") Long userId);
}