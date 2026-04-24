package com.latticematrix.matrixestate.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RegisterRequest {
//    private String username;
    private String fullName;
    private String email;
    private String password;
    private String employeeId;
    private Long managerId;
    private String phone;
    private String role; // e.g. ROLE_ADMIN (validation in service)
    private Long companyId; // optional (for admin/manager/associate)
}
