package com.latticematrix.matrixestate.model;

import lombok.Data;

@Data
public class PropertyTypeInfo {
    private Long id;
    private String name;
    private String description;
    private Boolean active;
}
