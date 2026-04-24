package com.latticematrix.matrixestate.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Builder;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CityInfo {
    private Long id;
    private String name;
    private Long stateId;
}