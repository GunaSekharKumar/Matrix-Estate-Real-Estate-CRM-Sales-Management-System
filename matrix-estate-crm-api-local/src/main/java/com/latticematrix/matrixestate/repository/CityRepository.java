package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CityRepository extends JpaRepository<City, Long> {
    // This is required for the controller to work
    List<City> findAllByStateId(Long stateId);
}