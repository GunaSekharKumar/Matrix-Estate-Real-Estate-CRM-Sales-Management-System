package com.latticematrix.matrixestate.business;

import com.latticematrix.matrixestate.model.LeadInfo;
import org.springframework.data.domain.Page;

public interface LeadBusiness {

    /**
     * Creates a new Lead entry.
     */
    LeadInfo createLead(LeadInfo info);

    /**
     * Updates lead details.
     */
    LeadInfo updateLead(Long id, LeadInfo info);

    /**
     * Deletes a lead.
     */
    void deleteLead(Long id);

    /**
     * Fetches a single lead by ID.
     */
    LeadInfo getLead(Long id);

    // =========================================================================
    // PAGINATED READ OPERATIONS (With Search Filter)
    // =========================================================================

    /**
     * Main Search & Filter Method.
     * @param search Text search for Name or Phone.
     */
    Page<LeadInfo> getAllLeads(Long filterCompanyId, String status, Long assigneeId, String unitNumber, String search, int page, int size);

    /**
     * Fetches leads assigned to a specific user (or their team if manager).
     * @param search Text search for Name or Phone.
     */
    Page<LeadInfo> getLeadsByUser(Long userId, String status, String unitNumber, String search, int page, int size);

    /**
     * Smart Fetch: Returns leads based on the logged-in user's Role Scope.
     */
    Page<LeadInfo> getLeadsForScope(Long companyId, int page, int size);

    /**
     * Fetches all leads for a specific company (Admin view).
     */
    Page<LeadInfo> getLeadsByCompany(Long companyId, int page, int size);

    // =========================================================================
    // METRICS
    // =========================================================================

    long getCompanyLeadCount();

    void confirmBooking(Long leadId, Long unitId);
}