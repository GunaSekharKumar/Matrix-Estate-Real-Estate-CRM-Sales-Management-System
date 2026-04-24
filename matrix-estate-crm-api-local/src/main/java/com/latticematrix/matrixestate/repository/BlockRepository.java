package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.Block;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BlockRepository extends JpaRepository<Block, Long> {

    // =========================================================================
    // 1. RETRIEVAL METHODS
    // =========================================================================

    /**
     * Fetch all blocks for a specific property, ordered by ID (creation order).
     * Useful for dropdowns to keep "Block A", "Block B" in sequence.
     */
    List<Block> findAllByPropertyIdOrderByIdAsc(Long propertyId);

    /**
     * Fetch all blocks for a specific property (Standard JpaRepository alias).
     */
    List<Block> findByPropertyId(Long propertyId);

    /**
     * Fetch all blocks belonging to a company (Admin / Audit usage).
     */
    List<Block> findAllByCompanyId(Long companyId);


    // =========================================================================
    // 2. VALIDATION & CHECKS
    // =========================================================================

    /**
     * Check if a property has any blocks configured.
     */
    Boolean existsByPropertyId(Long propertyId);

    /**
     * Check if a Block Name already exists in this Property (Case Insensitive).
     * Prevents "Block A" and "block a" from being created in the same property.
     */
    @Query("SELECT COUNT(b) > 0 FROM Block b WHERE b.property.id = :propertyId AND LOWER(b.name) = LOWER(:name)")
    boolean existsByPropertyIdAndNameIgnoreCase(@Param("propertyId") Long propertyId, @Param("name") String name);

    /**
     * Check duplicate name excluding a specific ID (for Updates).
     */
    @Query("SELECT COUNT(b) > 0 FROM Block b WHERE b.property.id = :propertyId AND LOWER(b.name) = LOWER(:name) AND b.id != :excludeId")
    boolean existsByPropertyIdAndNameIgnoreCaseAndIdNot(@Param("propertyId") Long propertyId, @Param("name") String name, @Param("excludeId") Long excludeId);
}