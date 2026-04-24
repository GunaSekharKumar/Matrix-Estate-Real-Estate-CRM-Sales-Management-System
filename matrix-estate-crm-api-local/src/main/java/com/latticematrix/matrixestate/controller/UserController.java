package com.latticematrix.matrixestate.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.latticematrix.matrixestate.business.UserBusiness;
import com.latticematrix.matrixestate.model.AssignmentRequest; // [ADDED]
import com.latticematrix.matrixestate.model.PaginationRequest;
import com.latticematrix.matrixestate.model.RegisterRequest;
import com.latticematrix.matrixestate.model.UserInfo;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class UserController {

    private final UserBusiness userBusiness;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','ADMIN','MANAGER')")
    public ResponseEntity<UserInfo> createUser(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(userBusiness.createUserBasedOnRole(request));
    }

    @PostMapping("/assign-properties")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<String> assignProperties(@RequestBody AssignmentRequest request) {
        log.info("API: Assigning properties to User ID: {}", request.getManagerId());
        userBusiness.assignPropertiesToManager(request);
        return ResponseEntity.ok("Properties assigned successfully.");
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserInfo> updateUser(@PathVariable Long id, @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(userBusiness.updateUser(id, request));
    }

    @GetMapping("/current")
    public ResponseEntity<UserInfo> getCurrentUser() {
        return ResponseEntity.ok(userBusiness.getCurrentUser());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserInfo> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userBusiness.getUserById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public ResponseEntity<Page<UserInfo>> getAllUsers(
            @RequestParam(required = false) Long companyId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String direction) {
        PaginationRequest pageReq = new PaginationRequest(page, size, sortBy, direction);
        return ResponseEntity.ok(userBusiness.listUsersByCompany(companyId, pageReq));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','ADMIN','MANAGER')")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            @RequestParam(defaultValue = "DEACTIVATE") String action) {
        userBusiness.manageUserStatus(id, action);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<Page<UserInfo>> searchUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String companyName,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long managerId,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(
                userBusiness.searchUsers(role, companyName, companyId, managerId, searchTerm, active, page, size));
    }

    @GetMapping("/associates")
    public ResponseEntity<List<UserInfo>> getAssociates() {
        return ResponseEntity.ok(userBusiness.getAssociates());
    }

    @GetMapping("/manager-associates")
    public ResponseEntity<List<UserInfo>> getMyAssociates() {
        return ResponseEntity.ok(userBusiness.getAssociatesByManager(null));
    }

    @GetMapping("/managers")
    public ResponseEntity<List<UserInfo>> getManagers(@RequestParam(required = false) Long companyId) {
        return ResponseEntity.ok(userBusiness.getManagersByCompany(companyId));
    }

    @PutMapping("/{id}/lock")
    public ResponseEntity<Void> lockUser(@PathVariable Long id) {
        userBusiness.lockUser(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/unlock")
    public ResponseEntity<Void> unlockUser(@PathVariable Long id) {
        userBusiness.unlockUser(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<Void> changeUserRole(@PathVariable Long id, @RequestParam String role) {
        userBusiness.changeUserRole(id, role);
        return ResponseEntity.ok().build();
    }
}