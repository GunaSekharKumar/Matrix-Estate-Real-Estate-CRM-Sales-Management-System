package com.latticematrix.matrixestate.business.impl;

import com.latticematrix.matrixestate.business.LocationBusiness;
import com.latticematrix.matrixestate.model.mapper.DtoMapper;
import com.latticematrix.matrixestate.model.CityInfo;
import com.latticematrix.matrixestate.model.StateInfo;
import com.latticematrix.matrixestate.repository.CityRepository;
import com.latticematrix.matrixestate.repository.StateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service Implementation for Location Management.
 * Handles retrieval of States and Cities for dropdowns and address selection.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LocationBusinessImpl implements LocationBusiness {

    private final StateRepository stateRepository;
    private final CityRepository cityRepository;
    private final DtoMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<StateInfo> getAllStates() {
        log.debug("Fetching all available states");
        return stateRepository.findAll().stream()
                .map(mapper::toStateInfo)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CityInfo> getCitiesByState(Long stateId) {
        log.debug("Fetching cities for State ID: {}", stateId);
        return cityRepository.findAllByStateId(stateId).stream()
                .map(mapper::toCityInfo)
                .collect(Collectors.toList());
    }
}