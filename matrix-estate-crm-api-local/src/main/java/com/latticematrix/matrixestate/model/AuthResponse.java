package com.latticematrix.matrixestate.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private String username;
    private String roles;
    private Long companyId;
    private Long userId;
    private String companyName;
}
