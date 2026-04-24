package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.UnitBusiness;
import com.latticematrix.matrixestate.model.UnitAssignmentRequest;
import com.latticematrix.matrixestate.model.UnitInfo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for managing Real Estate Inventory Units.
 * Supports CRUD, Status Toggles, Assignment, and Visualization endpoints.
 */
@RestController
@RequestMapping("/api/units")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class UnitController {

    private final UnitBusiness unitBusiness;

    // =========================================================================
    // 1. CRUD OPERATIONS
    // =========================================================================

    @PostMapping
    public ResponseEntity<UnitInfo> createUnit(@RequestBody UnitInfo info) {
        return ResponseEntity.ok(unitBusiness.createUnit(info));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UnitInfo> updateUnit(@PathVariable Long id, @RequestBody @Valid UnitInfo info) {
        return ResponseEntity.ok(unitBusiness.updateUnit(id, info));
    }

    /**
     * Toggles the Active/Inactive state
     * Example: PUT /api/units/101/status?active=false
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<Void> updateUnitStatus(
            @PathVariable Long id,
            @RequestParam Boolean active
    ) {
        log.info("Request to set Unit ID {} status to active={}", id, active);
        unitBusiness.updateUnitStatus(id, active);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUnit(@PathVariable Long id) {
        unitBusiness.deleteUnit(id);
        return ResponseEntity.noContent().build();
    }

    // =========================================================================
    // 2. RETRIEVAL ENDPOINTS
    // =========================================================================

    @GetMapping("/{id}")
    public ResponseEntity<UnitInfo> getUnit(@PathVariable Long id) {
        return ResponseEntity.ok(unitBusiness.getUnit(id));
    }

    /**
     * Fetches ALL units for a property
     * Optimized for Visual Layout Maps (Ordered by Block -> Floor -> Unit).
     */
    @GetMapping("/properties/{propertyId}")
    public ResponseEntity<List<UnitInfo>> getUnitsForLayout(@PathVariable Long propertyId) {
        return ResponseEntity.ok(unitBusiness.getUnitsForLayout(propertyId));
    }

    /**
     * Main Search Endpoint
     * Used for Tables/Grids where you need to filter and page through results.
     */
    @GetMapping("/all")
    public ResponseEntity<Page<UnitInfo>> getAllUnits(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String unitNumber,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long propertyId,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Boolean active
    ) {
        return ResponseEntity.ok(unitBusiness.getAllUnits(page, size, unitNumber, status, propertyId,companyId,active));
    }

    // =========================================================================
    // 3. ACTIONS
    // =========================================================================

    @PostMapping("/assign")
    public ResponseEntity<Void> assignUnit(@RequestBody UnitAssignmentRequest request) {
        unitBusiness.assignUnitToCustomer(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/lead-counts/{propertyId}")
    public ResponseEntity<Map<Long, Integer>> getLeadCounts(@PathVariable Long propertyId) {
        return ResponseEntity.ok(unitBusiness.getUnitLeadCounts(propertyId));
    }
}