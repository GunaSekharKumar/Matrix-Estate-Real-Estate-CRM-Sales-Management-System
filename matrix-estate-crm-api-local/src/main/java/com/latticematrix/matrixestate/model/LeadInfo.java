package com.latticematrix.matrixestate.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Data Transfer Object (DTO) for Sales Leads.
 * Encapsulates all lead-related data including contact details, status,
 * property interests, and specific unit interests.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LeadInfo {

    private Long id;

    // -------------------------------------------------------------------------
    // CONTACT DETAILS
    // -------------------------------------------------------------------------

    @NotBlank(message = "Lead Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String leadName;

    /**
     * Primary contact number.
     * Backend expects 10 digits. Frontend handles masking logic.
     */
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must be exactly 10 digits")
    private String phone;

    @Pattern(regexp = "^[0-9]{10}$", message = "Alternate Phone number must be exactly 10 digits")
    private String alternatePhone;

    @Email(message = "Invalid email format")
    private String email;

    @Size(max = 500, message = "Address cannot exceed 500 characters")
    private String address;

    private String location;

    private String profession;

    private String referenceSource;

    @Pattern(regexp = "^[0-9]{12}$", message = "Aadhar number must be 12 digits")
    private String aadhar;

    // -------------------------------------------------------------------------
    // STATUS & METADATA
    // -------------------------------------------------------------------------

    // Supports: "NEW", "CONTACTED", "NEGOTIATION_COMPLETED", "WON", "LOST"
    @NotBlank(message = "Status is required")
    private String status;

    private String unitStatus;

    @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
    private String notes;

    private LocalDateTime contactedAt;
    private LocalDateTime createdAt;

    private Boolean isConverted;
    private LocalDateTime conversionDate;

    // -------------------------------------------------------------------------
    // RELATIONSHIPS
    // -------------------------------------------------------------------------

    private Long customerId;
    private String customerName;

    // Primary Property Interest (Single)
    @Positive(message = "Property ID must be a positive number")
    private Long propertyId;
    private String propertyName;

    // Multiple General Property Interests
    private Set<Long> interestedPropertyIds;
    private List<String> interestedPropertyNames;

    // Primary Unit Interest (Single - Legacy support or specific allocation)
    @Positive(message = "Unit ID must be a positive number")
    private Long unitId;
    private String unitNumber;

    // Multiple Specific Unit Interests (New Requirement)
    // Allows selecting multiple units (e.g., Unit 101, Unit 102) across properties
    private List<Long> interestedUnitIds;
    private List<String> interestedUnitNumbers;

    // Structured Detailed Interest List (Unit + Property)
    private List<UnitInterestDTO> interestedUnitsDetails;

    @Positive(message = "Assignee ID must be a positive number")
    private Long assigneeId;
    private String assigneeName;

    private Long createdById;
    private String createdByName;

    @NotNull(message = "Company ID is required")
    @Positive(message = "Company ID must be positive")
    private Long companyId;

    // -------------------------------------------------------------------------
    // ASSETS
    // -------------------------------------------------------------------------

    private String profileImage;
    private String profileImageUrl;

    // -------------------------------------------------------------------------
    // INNER CLASS FOR STRUCTURED DETAILS
    // -------------------------------------------------------------------------
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UnitInterestDTO {
        private Long unitId;
        private String unitNumber;
        private String unitStatus;
        private Long propertyId;
        private String propertyName;
    }
}