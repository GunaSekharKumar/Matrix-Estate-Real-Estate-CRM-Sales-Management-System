package com.latticematrix.matrixestate.business.impl;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.latticematrix.matrixestate.business.BlockBusiness;
import com.latticematrix.matrixestate.business.PropertyBusiness;
import com.latticematrix.matrixestate.entity.Block;
import com.latticematrix.matrixestate.entity.Company;
import com.latticematrix.matrixestate.entity.Property;
import com.latticematrix.matrixestate.entity.PropertyType;
import com.latticematrix.matrixestate.entity.Unit;
import com.latticematrix.matrixestate.entity.User;
import com.latticematrix.matrixestate.model.PropertyInfo;
import com.latticematrix.matrixestate.model.PropertyTypeInfo;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.repository.CityRepository;
import com.latticematrix.matrixestate.repository.CompanyRepository;
import com.latticematrix.matrixestate.repository.PropertyRepository;
import com.latticematrix.matrixestate.repository.PropertyTypeRepository;
import com.latticematrix.matrixestate.repository.StateRepository;
import com.latticematrix.matrixestate.repository.UnitRepository;
import com.latticematrix.matrixestate.repository.UserRepository;
import com.latticematrix.matrixestate.util.AuthUtil;
import com.latticematrix.matrixestate.util.AwsS3Util;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PropertyBusinessImpl implements PropertyBusiness {

    // --- Repositories ---
    private final PropertyRepository propertyRepository;
    // private final BlockRepository blockRepository;
    private final UnitRepository unitRepository;
    private final CompanyRepository companyRepository;
    private final PropertyTypeRepository propertyTypeRepository;
    private final StateRepository stateRepository;
    private final CityRepository cityRepository;
    private final UserRepository userRepository;

    // --- Services ---
    private final BlockBusiness blockBusiness; // <--- Critical: Injected

    // --- Utilities ---
    private final DtoMapper mapper;
    private final AuthUtil authUtil;
    private final AwsS3Util awsS3Util;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    // =========================================================================
    // 1. CREATE OPERATIONS
    // =========================================================================

    /**
     * Creates a new Property.
     * <p>
     * Optimization: Uses JPA CascadeType.ALL to persist the Property and its
     * generated Blocks
     * in a single database transaction, reducing database round-trips.
     * </p>
     *
     * @param propertyRequest The DTO containing property details and block
     *                        configuration.
     * @return The persisted Property info.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PropertyInfo createProperty(PropertyInfo propertyRequest) {
        log.info("Initiating Property Creation for: {}", propertyRequest.getName());

        // 1. Validation & Reference Loading
        // ---------------------------------------------------------------------
        Company company = companyRepository.findById(propertyRequest.getCompanyId())
                .orElseThrow(() -> new EntityNotFoundException("Company not found"));

        if (Boolean.FALSE.equals(company.getActive())) {
            throw new IllegalStateException("Cannot create property for an INACTIVE Company.");
        }

        PropertyType typeEntity = propertyTypeRepository.findById(propertyRequest.getTypeId())
                .orElseThrow(() -> new EntityNotFoundException("Invalid Property Type ID."));

        // Duplicate Check
        String trimmedName = propertyRequest.getName().trim();
        if (propertyRepository.existsByCompanyIdAndNameIgnoreCaseAndTypeId(
                company.getId(), trimmedName, typeEntity.getId())) {
            throw new IllegalArgumentException("A property with this name and type already exists.");
        }

        // 2. Build Parent Entity (Property) - DO NOT SAVE YET
        // ---------------------------------------------------------------------
        Property property = Property.builder()
                .name(trimmedName)
                .address(propertyRequest.getAddress())
                .description(propertyRequest.getDescription())
                .status(propertyRequest.getStatus())
                .active(true)
                .type(typeEntity)
                .company(company)
                // Use Proxies for references where validation isn't strictly required to save
                // DB calls
                .state(propertyRequest.getStateId() != null
                        ? stateRepository.getReferenceById(propertyRequest.getStateId())
                        : null)
                .city(propertyRequest.getCityId() != null ? cityRepository.getReferenceById(propertyRequest.getCityId())
                        : null)
                .basePrice(propertyRequest.getBasePrice())
                .currency(propertyRequest.getCurrency())
                .imageUrl(propertyRequest.getImageUrl())
                .areaUnit(propertyRequest.getAreaUnit())
                .exclusive(Boolean.TRUE.equals(propertyRequest.getExclusive()))
                .blocks(new ArrayList<>()) // Initialize empty list for cascading
                .build();

        // 3. Prepare Child Entities (Blocks)
        // ---------------------------------------------------------------------
        String typeName = typeEntity.getName().toUpperCase();
        boolean isApartmentStructure = typeName.contains("APARTMENT") ||
                typeName.contains("BUILDING") ||
                typeName.contains("COMPLEX");

        if (isApartmentStructure) {
            List<String> blockNames = new ArrayList<>();

            // Determine Block Names
            if (propertyRequest.getBlockNames() != null && !propertyRequest.getBlockNames().isEmpty()) {
                blockNames.addAll(propertyRequest.getBlockNames());
            } else if (propertyRequest.getNumberOfBlocks() != null && propertyRequest.getNumberOfBlocks() > 0) {
                for (int i = 0; i < propertyRequest.getNumberOfBlocks(); i++) {
                    blockNames.add("Block " + (char) ('A' + i));
                }
            }

            for (String blockName : blockNames) {
                Block block = Block.builder()
                        .name(blockName)
                        .company(company)
                        .numberOfFloors(propertyRequest.getTotalFloors())
                        .unitsPerFloor(propertyRequest.getUnitsPerFloor())
                        .build();

                // Link Parent <-> Child for Cascade to work
                block.setProperty(property); // Child knows Parent
                property.getBlocks().add(block); // Parent knows Child
            }
        }

        // 4. PERSISTENCE (Single Transactional Save)
        // ---------------------------------------------------------------------
        // This saves the Property AND all linked Blocks in one go.
        Property savedProperty = propertyRepository.save(property);
        log.info("Persisted Property ID: {} with {} Blocks", savedProperty.getId(), savedProperty.getBlocks().size());

        // 5. Post-Persistence Logic (Async Unit Generation)
        // ---------------------------------------------------------------------
        if (isApartmentStructure && !savedProperty.getBlocks().isEmpty()) {
            // Trigger Async generation for each now-persisted block
            for (Block savedBlock : savedProperty.getBlocks()) {
                blockBusiness.generateUnitsAsync(
                        savedBlock.getId(),
                        savedBlock.getNumberOfFloors(),
                        savedBlock.getUnitsPerFloor(),
                        propertyRequest.getDefaultArea(),
                        propertyRequest.getDefaultPrice(),
                        propertyRequest.getDefaultUnitType(),
                        propertyRequest.getDefaultFacing());
            }
        } else {
            // Handle Open Plots / Ventures logic
            handleVentureAutoGeneration(savedProperty, propertyRequest);
        }

        return mapper.toPropertyInfo(savedProperty);
    }

    /**
     * Handles Auto-Generation ONLY for Open Plots / Ventures.
     */
    private void handleVentureAutoGeneration(Property property, PropertyInfo info) {
        int totalCount = (info.getTotalPlots() != null && info.getTotalPlots() > 0)
                ? info.getTotalPlots()
                : (info.getTotalUnits() != null ? info.getTotalUnits() : 0);

        if (totalCount <= 0)
            return;

        log.info("Auto-generating Venture: {} Units", totalCount);
        List<Unit> unitsBatch = new ArrayList<>();

        String prefix = "Plot ";
        String defaultType = "OPEN_PLOT";

        for (int i = 1; i <= totalCount; i++) {
            unitsBatch.add(Unit.builder()
                    .unitNumber(prefix + i)
                    .property(property)
                    .company(property.getCompany())
                    .status("AVAILABLE")
                    .active(true)
                    .area(0.0)
                    .price(BigDecimal.ZERO)
                    .type(defaultType)
                    .facing("N/A")
                    .block(null)
                    .floorNumber(0)
                    .build());
        }

        List<Unit> savedUnits = unitRepository.saveAll(unitsBatch);

        if (property.getUnits() == null) {
            property.setUnits(new HashSet<>(savedUnits));
        } else {
            property.getUnits().addAll(savedUnits);
        }

        log.info("Successfully saved and linked {} units.", savedUnits.size());
    }

    // =========================================================================
    // 2. UPDATE OPERATIONS
    // =========================================================================

    @Override
    public PropertyInfo updateProperty(Long id, PropertyInfo info) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Property not found with ID: " + id));

        if (!"SUPER_ADMIN".equals(authUtil.getLoggedInRole())) {
            authUtil.assertSameCompanyOrSuper(property.getCompany().getId());
        }

        if (info.getName() != null)
            property.setName(info.getName().trim());
        if (info.getTypeId() != null && !info.getTypeId().equals(property.getType().getId())) {
            property.setType(propertyTypeRepository.findById(info.getTypeId()).orElseThrow());
        }

        String newKey = extractS3Key(info.getImageUrl());
        if (newKey != null && !newKey.isBlank() && !newKey.equals(property.getImageUrl())) {
            if (property.getImageUrl() != null && !property.getImageUrl().isBlank()) {
                try {
                    awsS3Util.deleteFile(bucketName, property.getImageUrl());
                } catch (Exception ignored) {
                }
            }
            property.setImageUrl(newKey);
        }

        if (info.getAddress() != null)
            property.setAddress(info.getAddress());
        if (info.getDescription() != null)
            property.setDescription(info.getDescription());
        if (info.getBasePrice() != null)
            property.setBasePrice(info.getBasePrice());
        if (info.getCurrency() != null)
            property.setCurrency(info.getCurrency());
        if (info.getAreaUnit() != null)
            property.setAreaUnit(info.getAreaUnit());
        if (info.getStatus() != null)
            property.setStatus(info.getStatus());
        if (info.getExclusive() != null)
            property.setExclusive(info.getExclusive());

        return mapper.toPropertyInfo(propertyRepository.save(property));
    }

    // =========================================================================
    // 3. READ OPERATIONS (PAGINATED)
    // =========================================================================

    @Override
    public PropertyInfo getProperty(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));
        authUtil.assertSameCompanyOrSuper(property.getCompany().getId());
        return mapper.toPropertyInfo(property);
    }

    @Override
    public Page<PropertyInfo> getAllProperties(String name, String type, String state, String city, Boolean active,
            Long filterCompanyId, int page, int size) {
        Long targetCompanyId = authUtil.getLoggedInCompanyIdOrNull();

        if (targetCompanyId == null && authUtil.hasRole("SUPER_ADMIN")) {
            targetCompanyId = filterCompanyId;
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));

        Page<Property> propertiesPage = propertyRepository.searchProperties(
                targetCompanyId,
                (name != null && !name.isBlank()) ? name.trim() : null,
                (type != null && !type.isBlank()) ? type.trim() : null,
                (state != null && !state.isBlank()) ? state.trim() : null,
                (city != null && !city.isBlank()) ? city.trim() : null,
                active,
                pageable);

        return propertiesPage.map(mapper::toPropertyInfo);
    }

    // =========================================================================
    // 4. ASSIGNMENTS & STATUS
    // =========================================================================

    @Override
    public void assignManagerToProperty(Long propertyId, Long managerId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        if ("UPCOMING".equalsIgnoreCase(property.getStatus())) {
            throw new IllegalStateException("Cannot assign managers to UPCOMING properties.");
        }

        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (manager.getRoles().stream().noneMatch(r -> r.getName().contains("MANAGER"))) {
            throw new IllegalArgumentException("Selected user does not have Manager privileges.");
        }
        if (!property.getCompany().getId().equals(manager.getCompany().getId())) {
            throw new IllegalArgumentException("Cross-company assignment not allowed.");
        }

        property.getManagers().add(manager);
        propertyRepository.save(property);
    }

    @Override
    public void removeManagerFromProperty(Long propertyId, Long managerId) {
        Property property = propertyRepository.findById(propertyId).orElseThrow();
        property.getManagers().removeIf(u -> u.getId().equals(managerId));
        propertyRepository.save(property);
    }

    @Override
    public void updateAssociateAssignments(Long associateId, List<Long> targetPropertyIds) {
        User associate = userRepository.findById(associateId)
                .orElseThrow(() -> new EntityNotFoundException("Associate not found"));

        if (!associate.isActive())
            throw new IllegalStateException("Associate is inactive.");

        User currentUser = authUtil.getLoggedInUser();

        List<Property> managerProperties;
        if (authUtil.hasRole("MANAGER")) {
            managerProperties = propertyRepository.findByManagersIdAndActiveTrue(currentUser.getId());
        } else {
            managerProperties = propertyRepository.findAllByCompanyIdAndStatusNot(
                    associate.getCompany().getId(), "UPCOMING");
        }

        List<Property> propertiesToUpdate = new ArrayList<>();

        for (Property p : managerProperties) {
            boolean isAllowed = targetPropertyIds != null && targetPropertyIds.contains(p.getId());
            boolean currentlyAssigned = p.getAssignedAssociates().contains(associate);
            boolean changed = false;

            if (isAllowed && !currentlyAssigned) {
                p.getAssignedAssociates().add(associate);
                changed = true;
            } else if (!isAllowed && currentlyAssigned) {
                p.getAssignedAssociates().remove(associate);
                changed = true;
            }

            if (changed) {
                propertiesToUpdate.add(p);
            }
        }

        if (!propertiesToUpdate.isEmpty()) {
            propertyRepository.saveAll(propertiesToUpdate);
            log.info("Updated access for Associate ID {} on {} properties.", associateId, propertiesToUpdate.size());
        }

    }

    @Override
    public List<Long> getAssignedPropertyIds(Long associateId) {
        List<Long> assignedIds = propertyRepository.findIdsByAssignedAssociatesId(associateId);

        if (!assignedIds.isEmpty()) {
            return assignedIds;
        }

        User associate = userRepository.findById(associateId)
                .orElseThrow(() -> new EntityNotFoundException("Associate not found"));

        if (associate.getManager() != null) {
            return propertyRepository.findIdsByManagerId(associate.getManager().getId());
        }

        return new ArrayList<>();
    }

    // =========================================================================
    // 5. HELPER UTILS
    // =========================================================================

    private String extractS3Key(String fullUrl) {
        if (fullUrl == null || fullUrl.isBlank())
            return null;
        try {
            if (!fullUrl.startsWith("http"))
                return fullUrl;
            String path = URI.create(fullUrl).getPath();
            if (path.startsWith("/"))
                path = path.substring(1);
            return java.net.URLDecoder.decode(path, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Error parsing S3 URL", e);
            return fullUrl;
        }
    }

    @Override
    public List<PropertyInfo> getPropertiesByManager(Long managerId) {
        return propertyRepository.findByManagersIdAndActiveTrue(managerId).stream()
                .map(mapper::toPropertyInfo)
                .collect(Collectors.toList());
    }

    @Override
    public List<PropertyInfo> getPropertiesForLoggedInUser() {
        User user = authUtil.getLoggedInUser();

        if (authUtil.hasRole("SUPER_ADMIN")) {
            return propertyRepository.findAll().stream()
                    .map(mapper::toPropertyInfo)
                    .collect(Collectors.toList());
        }

        if (authUtil.hasRole("ADMIN")) {
            return propertyRepository.findAllByCompanyIdAndActiveTrue(user.getCompany().getId()).stream()
                    .map(mapper::toPropertyInfo)
                    .collect(Collectors.toList());
        }

        if (authUtil.hasRole("MANAGER")) {
            return propertyRepository.findByManagersIdAndActiveTrue(user.getId()).stream()
                    .map(mapper::toPropertyInfo)
                    .collect(Collectors.toList());
        }

        if (authUtil.hasRole("ASSOCIATE")) {
            List<Property> explicitProps = propertyRepository.findByAssignedAssociatesIdAndActiveTrue(user.getId());

            if (!explicitProps.isEmpty()) {
                return explicitProps.stream().map(mapper::toPropertyInfo).collect(Collectors.toList());
            }

            User associate = userRepository.findById(user.getId()).orElse(null);
            if (associate != null && associate.getManager() != null) {
                return propertyRepository.findByManagersIdAndActiveTrue(associate.getManager().getId()).stream()
                        .map(mapper::toPropertyInfo)
                        .collect(Collectors.toList());
            }
        }

        return new ArrayList<>();
    }

    @Override
    public void updatePropertyStatus(Long id, boolean active) {
        Property p = propertyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        if (!"SUPER_ADMIN".equals(authUtil.getLoggedInRole())) {
            authUtil.assertSameCompanyOrSuper(p.getCompany().getId());
        }

        p.setActive(active);
        propertyRepository.save(p);
        log.info("Property ID {} status updated to active={}", id, active);
    }

    @Override
    public void managePropertyStatus(Long propertyId, String action) {
        updatePropertyStatus(propertyId, "ACTIVATE".equalsIgnoreCase(action));
    }

    @Override
    public void deleteProperty(Long id) {
        managePropertyStatus(id, "DEACTIVATE");
    }

    @Override
    public List<PropertyInfo> getPropertiesByCompany(Long companyId) {
        return getAllProperties(null, null, null, null, null, companyId, 0, Integer.MAX_VALUE)
                .getContent();
    }

    @Override
    public List<PropertyTypeInfo> getAllPropertyTypes() {
        return propertyTypeRepository.findAll().stream()
                .map(mapper::toPropertyTypeInfo)
                .collect(Collectors.toList());
    }

    @Override
    public void assignAssociateToProperty(Long propertyId, Long associateId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        if ("UPCOMING".equalsIgnoreCase(property.getStatus())) {
            throw new IllegalStateException("Cannot assign associates to UPCOMING properties.");
        }

        User associate = userRepository.findById(associateId)
                .orElseThrow(() -> new EntityNotFoundException("Associate User not found"));

        if (associate.getRoles().stream().noneMatch(r -> r.getName().contains("ASSOCIATE"))) {
            throw new IllegalArgumentException("Selected user does not have Associate privileges.");
        }
        if (!property.getCompany().getId().equals(associate.getCompany().getId())) {
            throw new IllegalArgumentException("Cross-company assignment is strictly prohibited.");
        }

        property.getAssignedAssociates().add(associate);
        propertyRepository.save(property);
        log.info("Associate {} assigned to Property {}", associateId, propertyId);
    }

    @Override
    public void unassignAssociateFromProperty(Long propertyId, Long associateId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        boolean removed = property.getAssignedAssociates().removeIf(u -> u.getId().equals(associateId));

        if (removed) {
            propertyRepository.save(property);
            log.info("Associate {} removed from Property {}", associateId, propertyId);
        } else {
            log.warn("Attempted to unassign Associate {} but they were not linked to Property {}", associateId,
                    propertyId);
        }
    }

    @Override
    public List<PropertyInfo> getPropertiesAvailableForAssignment(Long companyId) {
        Long targetId = authUtil.determineTargetCompanyId(companyId);
        List<Property> rawProperties;

        if (targetId == null) {
            rawProperties = propertyRepository.findAll().stream()
                    .filter(Property::getActive)
                    .collect(Collectors.toList());
        } else {
            rawProperties = propertyRepository.findAllByCompanyIdAndActiveTrue(targetId);
        }

        return rawProperties.stream()
                .filter(p -> p.getStatus() == null || !"UPCOMING".equalsIgnoreCase(p.getStatus()))
                .map(mapper::toPropertyInfo)
                .collect(Collectors.toList());
    }
}