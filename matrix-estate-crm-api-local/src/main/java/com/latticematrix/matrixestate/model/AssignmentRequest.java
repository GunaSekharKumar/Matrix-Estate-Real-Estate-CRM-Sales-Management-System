package com.latticematrix.matrixestate.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssignmentRequest {

    private Long managerId;

    // List of Property IDs to assign
    private List<Long> propertyIds;

    // If true, these properties become "Totally Given" (Exclusive) to this manager
    private boolean exclusive;
}