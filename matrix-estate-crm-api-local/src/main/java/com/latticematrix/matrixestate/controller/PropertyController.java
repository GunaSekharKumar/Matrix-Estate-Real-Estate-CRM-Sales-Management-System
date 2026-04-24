package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.PropertyBusiness;
import com.latticematrix.matrixestate.model.PropertyInfo;
import com.latticematrix.matrixestate.model.PropertyTypeInfo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page; // <--- IMPERATIVE IMPORT
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/properties")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class PropertyController {

    private final PropertyBusiness propertyBusiness;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','ADMIN')")
    public ResponseEntity<PropertyInfo> createProperty(@RequestBody @Valid PropertyInfo info) {
        log.info("API: Create Property '{}'", info.getName());
        return ResponseEntity.ok(propertyBusiness.createProperty(info));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','ADMIN')")
    public ResponseEntity<PropertyInfo> updateProperty(@PathVariable Long id, @RequestBody PropertyInfo info) {
        return ResponseEntity.ok(propertyBusiness.updateProperty(id, info));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PropertyInfo> getProperty(@PathVariable Long id) {
        return ResponseEntity.ok(propertyBusiness.getProperty(id));
    }


    @GetMapping
    public ResponseEntity<Page<PropertyInfo>> getAllProperties(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) String state,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Boolean active
    ) {

        return ResponseEntity.ok(
                propertyBusiness.getAllProperties(
                        name,
                        type,
                        state,
                        null,
                        active,
                        companyId,
                        (page != null) ? page : 0,
                        (size != null) ? size : 10

                )
        );
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<PropertyInfo>> getPropertiesByCompany(@PathVariable Long companyId) {
        return ResponseEntity.ok(propertyBusiness.getPropertiesByCompany(companyId));
    }

    // =========================================================================

    @GetMapping("/my-scope")
    public ResponseEntity<List<PropertyInfo>> getMyScopeProperties() {
        return ResponseEntity.ok(propertyBusiness.getPropertiesForLoggedInUser());
    }

    @GetMapping("/manager/{managerId}")
    public ResponseEntity<List<PropertyInfo>> getPropertiesByManager(@PathVariable Long managerId) {
        return ResponseEntity.ok(propertyBusiness.getPropertiesByManager(managerId));
    }

    @GetMapping("/types")
    public ResponseEntity<List<PropertyTypeInfo>> getPropertyTypes() {
        return ResponseEntity.ok(propertyBusiness.getAllPropertyTypes());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(@PathVariable Long id, @RequestParam boolean active) {
        propertyBusiness.updatePropertyStatus(id, active);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProperty(@PathVariable Long id) {
        propertyBusiness.deleteProperty(id);
        return ResponseEntity.noContent().build();
    }

    // --- Assignment Endpoints ---

    @PutMapping("/assign-manager/{id}")
    public ResponseEntity<Void> assignManager(@PathVariable Long id, @RequestParam Long managerId) {
        propertyBusiness.assignManagerToProperty(id, managerId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/remove-manager")
    public ResponseEntity<Void> removeManager(@PathVariable Long id, @RequestParam Long managerId) {
        propertyBusiness.removeManagerFromProperty(id, managerId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/associate-assignment/{associateId}")
    public ResponseEntity<List<Long>> getAssociateAssignments(@PathVariable Long associateId) {
        return ResponseEntity.ok(propertyBusiness.getAssignedPropertyIds(associateId));
    }

    @PostMapping("/associate-assignment/{associateId}")
    public ResponseEntity<Void> updateAssociateAssignments(@PathVariable Long associateId, @RequestBody List<Long> propertyIds) {
        propertyBusiness.updateAssociateAssignments(associateId, propertyIds);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/available-for-assignment")
    public ResponseEntity<List<PropertyInfo>> getPropertiesForAssignment(
            @RequestParam(required = false) Long companyId
    ) {
        return ResponseEntity.ok(propertyBusiness.getPropertiesAvailableForAssignment(companyId));
    }
}