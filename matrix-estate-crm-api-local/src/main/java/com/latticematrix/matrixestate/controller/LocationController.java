package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.LocationBusiness;
import com.latticematrix.matrixestate.model.CityInfo;
import com.latticematrix.matrixestate.model.StateInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class LocationController {

    private final LocationBusiness locationBusiness;

    // 1. Get All States (For State Dropdown)
    // Usage: GET http://localhost:8080/api/states
    @GetMapping("/states")
    public ResponseEntity<List<StateInfo>> getAllStates() {
        log.info("API: Get All States");
        return ResponseEntity.ok(locationBusiness.getAllStates());
    }

    // 2. Get Cities by State (For City Dropdown, filtered by selected State)
    // Usage: GET http://localhost:8080/api/cities/1
    @GetMapping("/cities/{stateId}")
    public ResponseEntity<List<CityInfo>> getCitiesByState(@PathVariable Long stateId) {
        log.info("API: Get Cities for State ID {}", stateId);
        return ResponseEntity.ok(locationBusiness.getCitiesByState(stateId));
    }
}