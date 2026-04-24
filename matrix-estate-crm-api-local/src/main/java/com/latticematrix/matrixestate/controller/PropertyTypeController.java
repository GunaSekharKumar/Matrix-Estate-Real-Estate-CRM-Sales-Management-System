package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.PropertyTypeBusiness;
import com.latticematrix.matrixestate.model.PropertyTypeInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; // Import this
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/property-types")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class PropertyTypeController {

    private final PropertyTypeBusiness business;

    @PostMapping
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ResponseEntity<PropertyTypeInfo> create(@RequestBody PropertyTypeInfo info) {
        return ResponseEntity.ok(business.create(info));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ResponseEntity<PropertyTypeInfo> update(@PathVariable Long id,
                                                   @RequestBody PropertyTypeInfo info) {
        return ResponseEntity.ok(business.update(id, info));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'ASSOCIATE')")
    public ResponseEntity<List<PropertyTypeInfo>> getAll() {
        return ResponseEntity.ok(business.getAll());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ResponseEntity<Void> changeStatus(@PathVariable Long id,
                                             @RequestParam boolean active) {
        business.changeStatus(id, active);
        return ResponseEntity.noContent().build();
    }
}