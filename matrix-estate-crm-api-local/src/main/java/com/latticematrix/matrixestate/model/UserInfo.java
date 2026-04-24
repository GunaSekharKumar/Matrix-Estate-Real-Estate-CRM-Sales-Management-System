package com.latticematrix.matrixestate.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data Transfer Object (DTO) for User operations.
 * <p>
 * This class encapsulates user-related data transferred between the client and the server.
 * It includes strict validation annotations to ensure data integrity before processing.
 * </p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserInfo {

    /**
     * Unique identifier for the user.
     * Null during creation, populated during updates/retrieval.
     */
    private Long id;

    /**
     * Corporate Employee ID.
     * Must be unique within the company.
     */
    @NotBlank(message = "Employee ID is required")
    @Size(max = 50, message = "Employee ID cannot exceed 50 characters")
    private String employeeId;

    /**
     * Unique username for login credentials.
     */
//    @NotBlank(message = "Username is required")
//    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
//    private String username;

    /**
     * Full legal name of the user.
     */
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    /**
     * Primary email address for communication and notifications.
     */
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    /**
     * Contact number.
     * Enforces a strict 10-digit format.
     */
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must be exactly 10 digits")
    private String phone;

    /**
     * ID of the company this user belongs to.
     * Mandatory for tenant isolation.
     */
    @NotNull(message = "Company ID is required")
    @Positive(message = "Company ID must be a positive number")
    private Long companyId;

    /**
     * Name of the company.
     * Read-only field used for display purposes.
     */
    private String companyName;

    /**
     * Account status.
     * True indicates the user is active and can log in; False indicates a soft delete or suspension.
     */
    private Boolean active;

    // -------------------------------------------------------------------------
    // ROLE MAPPING
    // -------------------------------------------------------------------------

    /**
     * List of roles assigned to the user (e.g., ADMIN, MANAGER, ASSOCIATE).
     * Used when returning user details.
     */
    private List<String> roles;

    /**
     * Single role selection.
     * Used primarily during the user registration process.
     */
    private String role;

    // -------------------------------------------------------------------------
    // HIERARCHY / MANAGER MAPPING
    // -------------------------------------------------------------------------

    /**
     * ID of the reporting manager.
     * Optional (e.g., Admin users may not have a manager).
     */
    @Positive(message = "Manager ID must be a positive number")
    private Long managerId;

    /**
     * Nested DTO containing lightweight details of the manager.
     * Used to display the manager's name without recursive deep fetching.
     */
    private UserInfo manager;
}