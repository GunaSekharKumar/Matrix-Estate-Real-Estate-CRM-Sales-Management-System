package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.Property;
import com.latticematrix.matrixestate.entity.PropertyType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PropertyTypeRepository extends JpaRepository<PropertyType, Long> {

    List<PropertyType> findByActiveTrue();

    Boolean existsByNameIgnoreCase(String name);
}
