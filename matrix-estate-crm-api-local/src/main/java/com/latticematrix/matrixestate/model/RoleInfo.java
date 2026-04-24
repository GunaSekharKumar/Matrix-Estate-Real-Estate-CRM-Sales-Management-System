package com.latticematrix.matrixestate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleInfo {
    private Long id;
    private String name;        // e.g., "MANAGER"
    private String description; // e.g., "Sales Manager"
}