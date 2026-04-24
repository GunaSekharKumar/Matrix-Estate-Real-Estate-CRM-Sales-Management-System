package com.latticematrix.matrixestate.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Data Transfer Object (DTO) for Inventory Units.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UnitInfo {

    private Long id;

    // -------------------------------------------------------------------------
    // CORE IDENTIFICATION
    // -------------------------------------------------------------------------

    @NotBlank(message = "Unit Number is required")
    @Size(max = 50, message = "Unit Number cannot exceed 50 characters")
    private String unitNumber;

    // --- Block Identification ---
    private Long blockId;
    private String blockName;

    @Min(value = 0, message = "Floor Number cannot be negative")
    private Integer floorNumber;

    // -------------------------------------------------------------------------
    // SPECIFICATIONS & PRICING
    // -------------------------------------------------------------------------

    @NotNull(message = "Area is required")
    @Min(value = 0, message = "Area cannot be negative")
    private Double area;

    @DecimalMin(value = "0.0", inclusive = true, message = "Price cannot be negative")
    private BigDecimal price;

    @Size(max = 50, message = "Facing direction cannot exceed 50 characters")
    private String facing;

    @Size(max = 50, message = "Type cannot exceed 50 characters")
    private String type; // e.g., "2BHK", "OPEN_PLOT"

    @Size(max = 500, message = "Description too long")
    private String description;

    // -------------------------------------------------------------------------
    // STATUS & ANALYTICS
    // -------------------------------------------------------------------------

    private Boolean active;
    private String statusStr;

    private LocalDateTime bookingDate;

    private Integer activeLeadCount;

    // -------------------------------------------------------------------------
    // CUSTOMER INFO (If Sold/Booked)
    // -------------------------------------------------------------------------

    private Long customerId;
    private String customerName;

    // -------------------------------------------------------------------------
    // PARENT HIERARCHY
    // -------------------------------------------------------------------------

    @NotNull(message = "Property ID is required")
    @Positive(message = "Property ID must be positive")
    private Long propertyId;
    private String propertyName;

    @NotNull(message = "Company ID is required")
    @Positive(message = "Company ID must be positive")
    private Long companyId;
}