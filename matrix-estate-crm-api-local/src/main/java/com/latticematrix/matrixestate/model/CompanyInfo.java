package com.latticematrix.matrixestate.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object (DTO) for Company operations.
 * <p>
 * Represents a tenant or organization within the system. Encapsulates
 * corporate details including tax identifiers (GST), contact info, and status.
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CompanyInfo {

    /**
     * Unique identifier for the company.
     */
    private Long id;

    /**
     * Legal registered name of the company.
     */
    @NotBlank(message = "Company Name is required")
    @Size(min = 2, max = 100, message = "Company Name must be between 2 and 100 characters")
    private String companyName;

    /**
     * Goods and Services Tax Identification Number (GSTIN).
     * Enforces standard 15-character alphanumeric format.
     */
    @NotBlank(message = "GST Number is required")
    @Size(min = 15, max = 15, message = "GST Number must be exactly 15 characters")
    @Pattern(regexp = "^[a-zA-Z0-9]+$", message = "GST Number must be alphanumeric")
    private String gstNumber;

    /**
     * Registered physical address.
     */
    @NotBlank(message = "Address is required")
    @Size(max = 500, message = "Address cannot exceed 500 characters")
    private String address;

    /**
     * Corporate contact number.
     * Enforces a 10-digit numeric format.
     */
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must be exactly 10 digits")
    private String phone;

    /**
     * Corporate email address.
     */
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    // -------------------------------------------------------------------------
    // STATUS
    // -------------------------------------------------------------------------

    /**
     * Operational status of the company.
     * True indicates the company can access the system; False indicates suspension.
     */
    private Boolean active;
}