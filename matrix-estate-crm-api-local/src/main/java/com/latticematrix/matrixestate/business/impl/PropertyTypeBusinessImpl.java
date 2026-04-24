package com.latticematrix.matrixestate.business.impl;

import com.latticematrix.matrixestate.business.PropertyTypeBusiness;
import com.latticematrix.matrixestate.entity.PropertyType;
import com.latticematrix.matrixestate.model.PropertyTypeInfo;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.repository.PropertyTypeRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service Implementation for Property Type Management.
 * Handles the configuration of property types (e.g., Apartment, Venture, Villa).
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PropertyTypeBusinessImpl implements PropertyTypeBusiness {

    private final PropertyTypeRepository propertyTypeRepository;
    private final DtoMapper mapper;

    @Override
    public PropertyTypeInfo create(PropertyTypeInfo info) {
        if (propertyTypeRepository.existsByNameIgnoreCase(info.getName())) {
            throw new IllegalArgumentException("Property type already exists: " + info.getName());
        }

        PropertyType type = PropertyType.builder()
                .name(info.getName())
                .description(info.getDescription())
                .active(true) // Default to active
                .build();

        return mapper.toPropertyTypeInfo(propertyTypeRepository.save(type));
    }

    @Override
    public PropertyTypeInfo update(Long id, PropertyTypeInfo info) {
        PropertyType type = propertyTypeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("PropertyType not found with ID: " + id));

        type.setName(info.getName());
        type.setDescription(info.getDescription());

        return mapper.toPropertyTypeInfo(propertyTypeRepository.save(type));
    }

    @Override
    public List<PropertyTypeInfo> getAll() {
        return propertyTypeRepository.findAll()
                .stream()
                .map(mapper::toPropertyTypeInfo)
                .toList();
    }

    @Override
    public void changeStatus(Long id, boolean active) {
        PropertyType type = propertyTypeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("PropertyType not found with ID: " + id));

        type.setActive(active);
        propertyTypeRepository.save(type);
    }
}