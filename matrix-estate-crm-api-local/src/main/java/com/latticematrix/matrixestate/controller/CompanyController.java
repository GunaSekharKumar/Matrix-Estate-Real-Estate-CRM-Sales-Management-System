package com.latticematrix.matrixestate.controller;

import com.latticematrix.matrixestate.business.CompanyBusiness;
import com.latticematrix.matrixestate.model.CompanyInfo;
import com.latticematrix.matrixestate.util.AuthUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class CompanyController {

    private final CompanyBusiness companyBusiness;
    private final AuthUtil authUtil;

    @PostMapping("/new")
    public ResponseEntity<CompanyInfo> createCompany(@RequestBody CompanyInfo info) {
        log.info("API: Create Company request for '{}'", info.getCompanyName());
        return ResponseEntity.ok(companyBusiness.createCompany(info));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompanyInfo> updateCompany(@PathVariable Long id, @RequestBody CompanyInfo info) {
        log.info("API: Update Company ID {}", id);
        return ResponseEntity.ok(companyBusiness.updateCompany(id, info));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CompanyInfo> getCompany(@PathVariable Long id) {
        log.info("API: Get Company ID {}", id);
        return ResponseEntity.ok(companyBusiness.getCompanyById(id));
    }

    @GetMapping
    public ResponseEntity<Page<CompanyInfo>> getAllCompanies(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String phone,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        return ResponseEntity.ok(
                companyBusiness.getAllCompanies(status, search, phone, page, size)
        );
    }

    @GetMapping("/dropdown")
    public ResponseEntity<List<CompanyInfo>> listCompaniesDropdown() {
        String role = authUtil.getLoggedInRole();
        Long companyId = authUtil.getLoggedInCompanyId();

        if ("SUPER_ADMIN".equals(role)) {
            return ResponseEntity.ok(companyBusiness.listCompanies());
        }

        if (companyId == null) {
            throw new SecurityException("User is not linked with any company.");
        }
        CompanyInfo myCompany = companyBusiness.getCompanyById(companyId);
        return ResponseEntity.ok(List.of(myCompany));
    }

    @PutMapping("status/{id}")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ResponseEntity<Void> manageCompanyStatus(
            @PathVariable Long id,
            @RequestParam String action
    ) {
        log.info("API: Changing Company Status ID: {} | Action: {}", id, action);
        companyBusiness.manageCompanyStatus(id, action);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/check-name")
    public ResponseEntity<Boolean> checkCompanyName(@RequestParam String name) {
        return ResponseEntity.ok(companyBusiness.existsByCompanyName(name));
    }
}