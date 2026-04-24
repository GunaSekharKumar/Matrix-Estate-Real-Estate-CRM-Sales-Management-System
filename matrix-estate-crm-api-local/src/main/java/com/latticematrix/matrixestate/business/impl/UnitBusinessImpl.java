package com.latticematrix.matrixestate.business.impl;

import com.latticematrix.matrixestate.business.UnitBusiness;
import com.latticematrix.matrixestate.entity.*;
import com.latticematrix.matrixestate.model.UnitAssignmentRequest;
import com.latticematrix.matrixestate.model.UnitInfo;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.repository.*;
import com.latticematrix.matrixestate.util.AuthUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UnitBusinessImpl implements UnitBusiness {

    private final UnitRepository unitRepository;
    private final PropertyRepository propertyRepository;
    private final BlockRepository blockRepository;
    private final LeadRepository leadRepository;
    private final DtoMapper mapper;
    private final AuthUtil authUtil;

    // =========================================================================
    // 1. CRUD OPERATIONS (MANUAL CREATION & UPDATE)
    // =========================================================================

    @Override
    public UnitInfo createUnit(UnitInfo info) {
        log.info("Creating Single Unit: {}", info.getUnitNumber());

        Property property = propertyRepository.findById(info.getPropertyId())
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        authUtil.assertSameCompanyOrSuper(property.getCompany().getId());

        // 1. Block Resolution (Optional)
        Block block = null;
        if (info.getBlockId() != null) {
            block = blockRepository.findById(info.getBlockId())
                    .orElseThrow(() -> new EntityNotFoundException("Block not found"));

            if (!block.getProperty().getId().equals(property.getId())) {
                throw new IllegalArgumentException("Mismatch: Selected Block does not belong to the selected Property.");
            }
        }

        // 2. Duplicate Check
        boolean exists;
        if (block != null) {
            exists = unitRepository.existsByBlockIdAndUnitNumberIgnoreCase(
                    block.getId(), info.getUnitNumber().trim()
            );
        } else {
            exists = unitRepository.existsByPropertyIdAndUnitNumberIgnoreCase(
                    property.getId(), info.getUnitNumber().trim()
            );
        }

        if (exists) {
            String location = (block != null) ? "Block " + block.getName() : "Property";
            throw new IllegalArgumentException("Unit number '" + info.getUnitNumber() + "' already exists in " + location + ".");
        }

        // 3. Build & Save
        Unit unit = Unit.builder()
                .unitNumber(info.getUnitNumber().trim())
                .block(block)
                .floorNumber(info.getFloorNumber() != null ? info.getFloorNumber() : 0)
                .area(info.getArea() != null ? info.getArea() : 0.0)
                .price(info.getPrice())
                .facing(info.getFacing())
                .type(info.getType())
                .status("AVAILABLE")
                .active(true)
                .property(property)
                .company(property.getCompany())
                .description(info.getDescription())
                .build();

        return mapper.toUnitInfo(unitRepository.save(unit));
    }

    @Override
    public UnitInfo updateUnit(Long id, UnitInfo info) {
        Unit unit = unitRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Unit not found with ID: " + id));

        if (!unit.getActive()) {
            throw new EntityNotFoundException("Cannot update a deleted unit.");
        }
        authUtil.assertSameCompanyOrSuper(unit.getCompany().getId());

        // 1. Validate Unit Number Change
        if (info.getUnitNumber() != null && !info.getUnitNumber().isBlank()
                && !info.getUnitNumber().equalsIgnoreCase(unit.getUnitNumber())) {

            String newNumber = info.getUnitNumber().trim();
            boolean exists;

            if (unit.getBlock() != null) {
                exists = unitRepository.existsByBlockIdAndUnitNumberIgnoreCaseAndIdNot(
                        unit.getBlock().getId(), newNumber, id
                );
            } else {
                exists = unitRepository.existsByPropertyIdAndUnitNumberIgnoreCaseAndIdNot(
                        unit.getProperty().getId(), newNumber, id
                );
            }

            if (exists) {
                throw new IllegalArgumentException("Unit number '" + newNumber + "' already exists.");
            }
            unit.setUnitNumber(newNumber);
        }

        // 2. Apply other updates
        if (info.getFloorNumber() != null) unit.setFloorNumber(info.getFloorNumber());
        if (info.getArea() != null) unit.setArea(info.getArea());
        if (info.getPrice() != null) unit.setPrice(info.getPrice());
        if (info.getDescription() != null) unit.setDescription(info.getDescription());
        if (info.getFacing() != null) unit.setFacing(info.getFacing());
        if (info.getType() != null) unit.setType(info.getType());

        if (info.getStatusStr() != null && !info.getStatusStr().isBlank()) {
            unit.setStatus(info.getStatusStr().toUpperCase());
        }

        return mapper.toUnitInfo(unitRepository.save(unit));
    }

    @Override
    @Transactional(readOnly = true)
    public UnitInfo getUnit(Long id) {
        return unitRepository.findById(id)
                .filter(Unit::getActive)
                .map(mapper::toUnitInfo)
                .orElseThrow(() -> new EntityNotFoundException("Unit not found"));
    }

    @Override
    public void deleteUnit(Long id) {
        Unit unit = unitRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Unit not found"));
        authUtil.assertSameCompanyOrSuper(unit.getCompany().getId());

        // Soft Delete
        unit.setActive(false);
        unitRepository.save(unit);
    }

    @Override
    public void updateUnitStatus(Long id, Boolean active) {
        Unit unit = unitRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Unit not found"));
        authUtil.assertSameCompanyOrSuper(unit.getCompany().getId());

        if (active && !unit.getProperty().getActive()) {
            throw new IllegalStateException("Cannot activate Unit because the Property is Inactive.");
        }
        unit.setActive(active);
        unitRepository.save(unit);
    }

    // =========================================================================
    // 2. RETRIEVAL & SEARCH (PAGINATED)
    // =========================================================================

    @Override
    public Page<UnitInfo> getAllUnits(int page, int size, String unitNumberFilter, String status, Long propertyId, Long filterCompanyId, Boolean active) { // <--- 1. Added Parameter
        User user = authUtil.getLoggedInUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

        Long targetCompanyId;

        if (authUtil.hasRole("SUPER_ADMIN")) {
            targetCompanyId = filterCompanyId;
        } else {
            if (user.getCompany() == null) {
                throw new IllegalStateException("Standard user must belong to a company.");
            }
            targetCompanyId = user.getCompany().getId();
        }

        // 2. Visibility Check (Manager/Associate Specifics)
        boolean restrictAccess = false;
        List<Long> allowedPropertyIds = null;

        if (!authUtil.hasAnyRole("ADMIN", "SUPER_ADMIN")) {
            restrictAccess = true;

            List<Property> assignedProperties;
            if (authUtil.hasRole("MANAGER")) {
                assignedProperties = propertyRepository.findByManagersIdAndActiveTrue(user.getId());
            } else {
                assignedProperties = propertyRepository.findByAssignedAssociatesIdAndActiveTrue(user.getId());
            }

            // B. Filter Hidden Properties ("UPCOMING")
            allowedPropertyIds = assignedProperties.stream()
                    .filter(p -> !"UPCOMING".equalsIgnoreCase(p.getStatus()))
                    .map(Property::getId)
                    .collect(Collectors.toList());

            if (allowedPropertyIds.isEmpty()) {
                return Page.empty();
            }
        }

        // 3. Dynamic Search
        Page<Unit> unitPage = unitRepository.searchUnits(
                targetCompanyId,
                propertyId,
                status,
                unitNumberFilter,
                active,
                restrictAccess,
                allowedPropertyIds,
                pageable
        );

        // 4. Enrich with Lead Counts
        return enrichWithLeadCounts(unitPage);
    }

    /**
     * Helper to fetch lead counts for a whole page of units in one query.
     */
    private Page<UnitInfo> enrichWithLeadCounts(Page<Unit> unitPage) {
        if (unitPage.isEmpty()) return unitPage.map(mapper::toUnitInfo);

        List<Long> unitIds = unitPage.getContent().stream().map(Unit::getId).collect(Collectors.toList());

        // Fetch counts for these specific units
        Map<Long, Integer> counts = getLeadCountsForUnitsInternal(unitIds);

        return unitPage.map(u -> {
            UnitInfo info = mapper.toUnitInfo(u);
            info.setActiveLeadCount(counts.getOrDefault(u.getId(), 0));
            return info;
        });
    }

    // =========================================================================
    // 3. LAYOUT & VISUALIZATION
    // =========================================================================

    @Override
    public List<UnitInfo> getUnitsForLayout(Long propertyId) {
        User user = authUtil.getLoggedInUser();

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        if ("UPCOMING".equalsIgnoreCase(property.getStatus()) && !authUtil.hasAnyRole("ADMIN", "SUPER_ADMIN")) {
            return Collections.emptyList();
        }

        if (!authUtil.hasAnyRole("ADMIN", "SUPER_ADMIN")) {
            boolean isAssigned = propertyRepository.isAssignedToUser(propertyId, user.getId());
            if (!isAssigned) {
                return Collections.emptyList();
            }
        }

        List<Unit> units = unitRepository.findAllByPropertyIdOrdered(propertyId);
        List<Long> unitIds = units.stream().map(Unit::getId).collect(Collectors.toList());

        Map<Long, Integer> interestCounts = getInterestCountsForUnitsInternal(unitIds);

        return units.stream().map(u -> {
            UnitInfo info = mapper.toUnitInfo(u);

            int count = interestCounts.getOrDefault(u.getId(), 0);
            info.setActiveLeadCount(count);

            return info;
        }).collect(Collectors.toList());
    }

    // =========================================================================
    // 4. BOOKING & REPORTS
    // =========================================================================

    @Override
    public void assignUnitToCustomer(UnitAssignmentRequest req) {
        Unit unit = unitRepository.findById(req.getUnitId())
                .orElseThrow(() -> new EntityNotFoundException("Unit not found"));

        if (!unit.getActive()) throw new EntityNotFoundException("Unit deleted.");
        if (!"AVAILABLE".equalsIgnoreCase(unit.getStatus())) throw new IllegalStateException("Unit not available.");

        unit.setStatus("BOOKED");
        unit.setBookingDate(LocalDateTime.now());
        unitRepository.save(unit);
    }

    @Override
    public Map<Long, Integer> getUnitLeadCounts(Long propertyId) {
        // Efficient Group-By query
        List<Object[]> results = leadRepository.countLeadsByPropertyIdGroupedByUnit(propertyId);

        return results.stream()
                .collect(Collectors.toMap(
                        obj -> (Long) obj[0],                 // Key: Unit
                        obj -> ((Number) obj[1]).intValue()
                ));
    }

    @Override
    public List<UnitInfo> getSoldUnitsReport(LocalDateTime startDate, LocalDateTime endDate) {
        User user = authUtil.getLoggedInUser();
        Long companyId = (user.getCompany() != null) ? user.getCompany().getId() : null;

        List<Unit> soldUnits = unitRepository.findSoldUnitsInRange(companyId, startDate, endDate);
        return soldUnits.stream().map(mapper::toUnitInfo).collect(Collectors.toList());
    }

    // =========================================================================
    // 5. INTERNAL HELPERS
    // =========================================================================

    @Override
    public List<UnitInfo> getUnitsForManagerProperties() {
        return Collections.emptyList(); // Deprecated/Unused
    }

    @Override
    public List<User> getManagersWithActiveProperties(Long companyId) {
        // This seems misplaced in UnitBusiness, but kept for compatibility
        List<Property> properties = propertyRepository.findAllByCompanyId(companyId);
        return properties.stream()
                .filter(p -> p.getManagers() != null && !p.getManagers().isEmpty())
                .flatMap(p -> p.getManagers().stream())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * Internal helper to fetch lead counts for a list of Unit IDs.
     * Uses the IN clause for efficiency.
     */
    private Map<Long, Integer> getLeadCountsForUnitsInternal(List<Long> unitIds) {
        if (unitIds == null || unitIds.isEmpty()) return Collections.emptyMap();

        List<Object[]> results = leadRepository.countActiveLeadsByUnitIds(unitIds);

        return results.stream()
                .collect(Collectors.toMap(
                        obj -> (Long) obj[0],
                        obj -> ((Number) obj[1]).intValue()
                ));
    }

    private Map<Long, Integer> getInterestCountsForUnitsInternal(List<Long> unitIds) {
        if (unitIds == null || unitIds.isEmpty()) return Collections.emptyMap();

        List<Object[]> results = leadRepository.countTotalActiveInterests(unitIds);

        return results.stream()
                .collect(Collectors.toMap(
                        obj -> (Long) obj[0],
                        obj -> ((Number) obj[1]).intValue()
                ));
    }
}