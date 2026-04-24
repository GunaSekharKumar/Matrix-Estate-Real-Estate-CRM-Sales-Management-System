package com.latticematrix.matrixestate.repository;

import com.latticematrix.matrixestate.entity.State;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StateRepository extends JpaRepository<State, Long> {
}