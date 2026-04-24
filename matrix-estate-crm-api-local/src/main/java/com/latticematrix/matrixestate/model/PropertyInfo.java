package com.latticematrix.matrixestate.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * Data Transfer Object (DTO) for Property operations.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PropertyInfo {

    private Long id;

    @Size(max = 50, message = "Property code cannot exceed 50 characters")
    private String propertyCode;

    @NotBlank(message = "Property name is required")
    @Size(min = 2, max = 150, message = "Property name must be between 2 and 150 characters")
    private String name;

    @Size(max = 2000, message = "Description cannot exceed 2000 characters")
    private String description;

    @NotBlank(message = "Address is required")
    private String address;

    @NotBlank(message = "Status is required")
    private String status;

    private Boolean active;

    // -------------------------------------------------------------------------
    // CLASSIFICATION & LOCATION
    // -------------------------------------------------------------------------

    @NotNull(message = "Property Type ID is required")
    @Positive(message = "Property Type ID must be positive")
    private Long typeId;
    private String typeName;

    @NotNull(message = "Company ID is required")
    @Positive(message = "Company ID must be positive")
    private Long companyId;
    private String companyName;

    @NotNull(message = "State ID is required")
    @Positive(message = "State ID must be positive")
    private Long stateId;
    private String stateName;

    @NotNull(message = "City ID is required")
    @Positive(message = "City ID must be positive")
    private Long cityId;
    private String cityName;

    // -------------------------------------------------------------------------
    // FINANCIALS & SPECS
    // -------------------------------------------------------------------------

    @DecimalMin(value = "0.0", inclusive = true, message = "Base price cannot be negative")
    private BigDecimal basePrice;

    private String currency;
    private String areaUnit;
    private Boolean exclusive;
    private String imageUrl;

    @Min(value = 0, message = "Total units cannot be negative")
    private Integer totalUnits;

    private String managerNames;

    // -------------------------------------------------------------------------
    // AUTO-GENERATION CONFIGURATION
    // -------------------------------------------------------------------------

    private Boolean autoGenerate;

    /**
     * For Apartments: List of Block Names.
     */
    private List<String> blockNames;

    /**
     * FIX: Changed Min to 0 to allow apartments to have 0 plots.
     * FIX: Added @JsonProperty to map frontend "numberOfPlots".
     */
    @Min(value = 0, message = "Total plots cannot be negative")
    private Integer totalPlots;

    /**
     * FIX: Changed Min to 0.
     */
    @Min(value = 0, message = "Total floors cannot be negative")
    private Integer totalFloors;

    /**
     * FIX: Changed Min to 0.
     */
    @Min(value = 0, message = "Units per floor cannot be negative")
    private Integer unitsPerFloor;

    @Min(value = 0, message = "Number of blocks cannot be negative")
    private Integer numberOfBlocks;

    private Double defaultArea;
    private BigDecimal defaultPrice;
    private String defaultUnitType;
    private String defaultFacing;

    // -------------------------------------------------------------------------
    // INVENTORY LISTS
    // -------------------------------------------------------------------------

    private List<BlockInfo> blocks;
    private List<UnitInfo> units;
}