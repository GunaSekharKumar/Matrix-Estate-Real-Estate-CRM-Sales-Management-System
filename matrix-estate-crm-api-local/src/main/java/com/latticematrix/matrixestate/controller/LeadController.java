package com.latticematrix.matrixestate.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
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

import com.latticematrix.matrixestate.business.LeadBusiness;
import com.latticematrix.matrixestate.model.LeadInfo;
import com.latticematrix.matrixestate.util.AuthUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/leads")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class LeadController {

    private final LeadBusiness leadBusiness;
    private final AuthUtil authUtil;

    /**
     * Main Search Endpoint (Used by Grids/Tables)
     */
    @GetMapping
    public ResponseEntity<Page<LeadInfo>> getAllLeads(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String unitNumber,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return ResponseEntity.ok(
                leadBusiness.getAllLeads(companyId,
                        status,
                        assigneeId,
                        unitNumber,
                        search,
                        getPage(page),
                        getSize(size)));
    }

    @GetMapping("/scope")
    public ResponseEntity<Page<LeadInfo>> getLeadsByScope(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Long myCompanyId = authUtil.getLoggedInUser().getCompany().getId();
        return ResponseEntity.ok(
                leadBusiness.getLeadsForScope(myCompanyId, getPage(page), getSize(size)));
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<Page<LeadInfo>> getLeadsByCompany(
            @PathVariable Long companyId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return ResponseEntity.ok(
                leadBusiness.getLeadsByCompany(companyId, getPage(page), getSize(size)));
    }

    @GetMapping("/my-leads")
    public ResponseEntity<Page<LeadInfo>> getMyLeads(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String unitNumber,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Long currentUserId = authUtil.getLoggedInUser().getId();

        return ResponseEntity.ok(
                leadBusiness.getLeadsByUser(
                        currentUserId,
                        status,
                        unitNumber,
                        search,
                        getPage(page),
                        getSize(size)));
    }

    @GetMapping("/count")
    public ResponseEntity<Long> getLeadCount() {
        return ResponseEntity.ok(leadBusiness.getCompanyLeadCount());
    }

    @PostMapping
    public ResponseEntity<LeadInfo> createLead(@RequestBody LeadInfo info) {
        return ResponseEntity.ok(leadBusiness.createLead(info));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LeadInfo> updateLead(@PathVariable Long id, @RequestBody LeadInfo info) {
        return ResponseEntity.ok(leadBusiness.updateLead(id, info));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeadInfo> getLead(@PathVariable Long id) {
        return ResponseEntity.ok(leadBusiness.getLead(id));
    }

    @PostMapping("/{id}/book-unit/{unitId}")
    public ResponseEntity<Void> bookUnit(@PathVariable Long id, @PathVariable Long unitId) {
        leadBusiness.confirmBooking(id, unitId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLead(@PathVariable Long id) {
        leadBusiness.deleteLead(id);
        return ResponseEntity.noContent().build();
    }

    private int getPage(Integer page) {
        return (page != null) ? page : 0;
    }

    private int getSize(Integer size) {
        return (size != null) ? size : 10;
    }
}