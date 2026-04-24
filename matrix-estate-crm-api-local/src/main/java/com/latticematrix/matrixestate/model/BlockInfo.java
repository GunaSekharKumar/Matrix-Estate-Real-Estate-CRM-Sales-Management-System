package com.latticematrix.matrixestate.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BlockInfo {

    private Long id;
    private String name;        // "Block A"

    private Long propertyId;
    private String propertyName;

    private Long companyId;

    private Double defaultArea;
    private BigDecimal defaultPrice;
    private String defaultUnitType;
    private String defaultFacing;


    private Integer numberOfFloors;
    private Integer unitsPerFloor;


}