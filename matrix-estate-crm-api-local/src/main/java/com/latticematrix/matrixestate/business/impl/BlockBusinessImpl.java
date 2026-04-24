package com.latticematrix.matrixestate.business.impl;

import com.latticematrix.matrixestate.business.BlockBusiness;
import com.latticematrix.matrixestate.entity.Block;
import com.latticematrix.matrixestate.entity.Property;
import com.latticematrix.matrixestate.entity.Unit;
import com.latticematrix.matrixestate.model.BlockInfo;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.repository.BlockRepository;
import com.latticematrix.matrixestate.repository.PropertyRepository;
import com.latticematrix.matrixestate.repository.UnitRepository;
import com.latticematrix.matrixestate.util.AuthUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class BlockBusinessImpl implements BlockBusiness {

    private final BlockRepository blockRepository;
    private final PropertyRepository propertyRepository;
    private final UnitRepository unitRepository;
    private final DtoMapper mapper;
    private final AuthUtil authUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BlockInfo createBlock(BlockInfo info) {
        log.info("Request to create Block for Property ID: {}", info.getPropertyId());

        if (info.getPropertyId() == null) {
            throw new IllegalArgumentException("Property ID is required to create a Block");
        }

        // 1. Load and Validate Property
        Property property = propertyRepository.findById(info.getPropertyId())
                .orElseThrow(() -> new EntityNotFoundException("Property not found with ID: " + info.getPropertyId()));

        authUtil.assertSameCompanyOrSuper(property.getCompany().getId());

        // 2. Validate Type (Optional warning)
        String typeName = property.getType().getName().toUpperCase();
        if (!typeName.contains("APARTMENT") && !typeName.contains("BUILDING") && !typeName.contains("COMPLEX")) {
            log.warn("Creating a block for a non-apartment type: {}", typeName);
        }

        // 3. Duplicate Name Check
        if (blockRepository.existsByPropertyIdAndNameIgnoreCase(property.getId(), info.getName().trim())) {
            throw new IllegalArgumentException("Block '" + info.getName() + "' already exists in this property.");
        }

        // 4. Create & Save Block (Synchronous)
        Block block = Block.builder()
                .name(info.getName().trim())
                .property(property)
                .company(property.getCompany())
                .build();

        Block savedBlock = blockRepository.save(block);
        log.info("Block created successfully with ID: {}", savedBlock.getId());

        // 5. Trigger Async Unit Generation
        if (info.getNumberOfFloors() != null && info.getNumberOfFloors() > 0 &&
                info.getUnitsPerFloor() != null && info.getUnitsPerFloor() > 0) {

            // Pass DTO values to the async method
            generateUnitsAsync(
                    savedBlock.getId(),
                    info.getNumberOfFloors(),
                    info.getUnitsPerFloor(),
                    info.getDefaultArea(),
                    info.getDefaultPrice(),
                    info.getDefaultUnitType(),
                    info.getDefaultFacing()
            );
        }

        return mapper.toBlockInfo(savedBlock);
    }

    /**
     * OPTIMIZED GENERATION:
     * 1. Runs in a background thread (@Async).
     * 2. Uses 'REQUIRES_NEW' to ensure a fresh transaction.
     * 3. Uses provided defaults (Area, Price, Type) instead of hardcoding 0.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generateUnitsAsync(Long blockId, int floors, int unitsPerFloor,
                                   Double defArea, BigDecimal defPrice, String defType, String defFacing) {

        // 1. Re-fetch block (Thread-safe)
        Block block = blockRepository.findById(blockId).orElse(null);
        if (block == null) return;

        log.info("Async: Generating units for Block {}...", block.getName());

        // 2. Determine Defaults (Handle Nulls)
        double area = (defArea != null) ? defArea : 0.0;
        BigDecimal price = (defPrice != null) ? defPrice : BigDecimal.ZERO;
        String type = (defType != null && !defType.isBlank()) ? defType : "2BHK";
        String facing = (defFacing != null) ? defFacing : "N/A";

        List<Unit> units = new ArrayList<>();

        // 3. Loop Logic
        for (int floor = 1; floor <= floors; floor++) {
            for (int u = 1; u <= unitsPerFloor; u++) {

                // Format: 101, 102... 1001, 1002...
                String unitNumber = String.format("%d%02d", floor, u);

                Unit unit = Unit.builder()
                        .unitNumber(unitNumber)
                        .block(block)
                        .floorNumber(floor)
                        .property(block.getProperty())
                        .company(block.getCompany())
                        .status("AVAILABLE")
                        .active(true)
                        .area(area)
                        .price(price)
                        .type(type)
                        .facing(facing)
                        .build();

                units.add(unit);
            }
        }

        // 4. Batch Save
        unitRepository.saveAll(units);
        log.info("Async: Successfully generated {} units for Block {}", units.size(), block.getName());
    }

    @Override
    public BlockInfo updateBlock(Long id, BlockInfo info) {
        Block block = blockRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Block not found with ID: " + id));

        authUtil.assertSameCompanyOrSuper(block.getCompany().getId());

        if (info.getName() != null && !info.getName().isBlank() && !info.getName().equalsIgnoreCase(block.getName())) {
            if (blockRepository.existsByPropertyIdAndNameIgnoreCaseAndIdNot(
                    block.getProperty().getId(), info.getName().trim(), id)) {
                throw new IllegalArgumentException("Block name '" + info.getName() + "' already exists.");
            }
            block.setName(info.getName().trim());
        }

        return mapper.toBlockInfo(blockRepository.save(block));
    }

    @Override
    @Transactional(readOnly = true)
    public BlockInfo getBlock(Long id) {
        Block block = blockRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Block not found"));
        authUtil.assertSameCompanyOrSuper(block.getCompany().getId());
        return mapper.toBlockInfo(block);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlockInfo> getBlocksByProperty(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new EntityNotFoundException("Property not found"));

        authUtil.assertSameCompanyOrSuper(property.getCompany().getId());

        return blockRepository.findAllByPropertyIdOrderByIdAsc(propertyId).stream()
                .map(mapper::toBlockInfo)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteBlock(Long id) {
        Block block = blockRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Block not found"));

        authUtil.assertSameCompanyOrSuper(block.getCompany().getId());

        blockRepository.deleteById(id);
        log.info("Block ID {} deleted", id);
    }
}