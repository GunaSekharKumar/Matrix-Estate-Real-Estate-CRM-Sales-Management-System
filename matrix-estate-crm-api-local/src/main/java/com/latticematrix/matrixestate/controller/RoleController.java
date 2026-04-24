package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.RoleBusiness;
import com.latticematrix.matrixestate.model.RoleInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; // Import this!
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class RoleController {

    private final RoleBusiness roleBusiness;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public ResponseEntity<List<RoleInfo>> getAllRoles() {
        log.info("API: Fetch all roles");
        return ResponseEntity.ok(roleBusiness.getAllRoles());
    }
}