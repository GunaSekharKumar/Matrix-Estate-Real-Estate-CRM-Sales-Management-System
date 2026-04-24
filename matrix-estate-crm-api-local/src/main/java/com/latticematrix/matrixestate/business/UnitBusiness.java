package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.entity.User;
import com.latticematrix.matrixestate.model.UnitAssignmentRequest;
import com.latticematrix.matrixestate.model.UnitInfo;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface UnitBusiness {

    // =========================================================================
    // 1. CRUD OPERATIONS
    // =========================================================================
    UnitInfo createUnit(UnitInfo info);

    UnitInfo updateUnit(Long id, UnitInfo info);

    UnitInfo getUnit(Long id);

    void deleteUnit(Long id);

    /**
     * Soft delete or restore a unit.
     */
    void updateUnitStatus(Long id, Boolean active);

    // =========================================================================
    // 2. RETRIEVAL & SEARCH (Paginated)
    // =========================================================================

    /**
     * Main search API with Pagination.
     * <p>
     * Replaces the old "Fetch All" logic. This passes the page request to the DB.
     *
     * @param page Zero-based page index.
     * @param size Page size (e.g., 10 or 20).
     * @param unitNumberFilter Exact match filter (Point 6 fix).
     * @param status Optional status filter (AVAILABLE/SOLD).
     * @return A Page of UnitInfo objects.
     */
    Page<UnitInfo> getAllUnits(int page, int size, String unitNumberFilter, String status, Long propertyId,Long companyId,Boolean active);

    // =========================================================================
    // 3. LAYOUT & VISUALIZATION (Non-Paginated)
    // =========================================================================

    /**
     * Fetches ALL units for a specific Property, intended for the Layout Map View.
     * <p>
     * Logic:
     * 1. Returns a List (not Page).
     * 2. Ordered by Block Name -> Floor Number -> Unit Number.
     * 3. Should populate `activeLeadCount` for color coding.
     */
    List<UnitInfo> getUnitsForLayout(Long propertyId);

    // =========================================================================
    // 4. BOOKING & REPORTS
    // =========================================================================

    void assignUnitToCustomer(UnitAssignmentRequest request);

    Map<Long, Integer> getUnitLeadCounts(Long propertyId);

    /**
     * Sales Report: Get units sold within a date range.
     */
    List<UnitInfo> getSoldUnitsReport(LocalDateTime startDate, LocalDateTime endDate);

    // =========================================================================
    // 5. DASHBOARD & HELPERS
    // =========================================================================

    List<UnitInfo> getUnitsForManagerProperties();

    List<User> getManagersWithActiveProperties(Long companyId);
}