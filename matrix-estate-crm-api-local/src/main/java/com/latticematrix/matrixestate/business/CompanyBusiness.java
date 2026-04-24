package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.model.CompanyInfo;
import com.latticematrix.matrixestate.model.PaginationRequest;
import org.springframework.data.domain.Page;

import java.util.List;

public interface CompanyBusiness {

    CompanyInfo createCompany(CompanyInfo dto);

    CompanyInfo updateCompany(Long id, CompanyInfo dto);

    // MODIFIED: Replaces simple delete with status management
    void manageCompanyStatus(Long id, String action);

    CompanyInfo getCompanyById(Long id);

    List<CompanyInfo> listCompanies(PaginationRequest pagination);
    List<CompanyInfo> listCompanies();

    boolean existsByCompanyName(String companyName);

    Page<CompanyInfo> getAllCompanies(String status, String searchTerm, String phone, int page, int size);
}