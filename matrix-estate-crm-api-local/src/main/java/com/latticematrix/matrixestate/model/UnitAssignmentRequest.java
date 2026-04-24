package com.latticematrix.matrixestate.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UnitAssignmentRequest {
    @NotNull
    private Long propertyId;
    @NotNull
    private Long unitId;
    @NotNull
    private Long customerId;
    private Double bookingAmount;
    private String paymentMode;
    private String notes;
}