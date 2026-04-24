package com.latticematrix.matrixestate.entity;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Represents a potential sales opportunity (Lead).
 * Stores contact details, preferences, and status tracking.
 */
@Entity
@Table(name = "leads")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Lead extends AuditColumns {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        // -------------------------------------------------------------------------
        // Contact Details
        // -------------------------------------------------------------------------
        @Column(nullable = false)
        @NotBlank(message = "Lead Name is required")
        @Size(min = 2, max = 100)
        private String leadName;

        @Column(nullable = false)
        @Size(min = 10, max = 10, message = "Phone number must be exactly 10 digits")
        @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must contain only 10 digits")
        private String phone;

        // New Requirement: Alternate Number
        @Column
        @Size(min = 10, max = 10, message = "Alternate Phone number must be exactly 10 digits")
        @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must contain only 10 digits")
        private String alternatePhone;

        @Column(unique = true)
        private String aadhar;

        @Column
        @Email(message = "Invalid email format")
        private String email;

        private String address;

        // New Requirement: Location (City/Area)
        @Column
        private String location;

        // New Requirement: Profession
        @Column
        private String profession;

        // New Requirement: Reference Source (Brochure, Digital Marketing, Personal Ref,
        // etc.)
        @Column
        private String referenceSource;

        // -------------------------------------------------------------------------
        // Lead Status & Tracking
        // -------------------------------------------------------------------------
        // Status now supports: NEW, CONTACTED, NEGOTIATION_COMPLETED, BOOKED, WON, LOST
        @Column(nullable = false)
        private String status;

        @Column(columnDefinition = "TEXT")
        private String notes;

        private LocalDateTime contactedAt;

        @Column(name = "profile_image_key", length = 500)
        private String profileImage;

        // -------------------------------------------------------------------------
        // Relationships
        // -------------------------------------------------------------------------

        // Primary Property Interest (General)
        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "property_id")
        private Property property;

        @Column(nullable = false)
        @Builder.Default
        private Boolean isConverted = false;

        @Column
        private LocalDateTime conversionDate;

        @OneToMany(mappedBy = "bookedBy", fetch = FetchType.LAZY)
        private Set<Unit> purchasedUnits = new HashSet<>();

        // New Requirement: Multiple Property Interests
        @ManyToMany(fetch = FetchType.LAZY)
        @JoinTable(name = "lead_property_interests", joinColumns = @JoinColumn(name = "lead_id"), inverseJoinColumns = @JoinColumn(name = "property_id"))
        @Builder.Default
        private Set<Property> interestedProperties = new HashSet<>();

        // Primary Unit Interest (Specific - Single Selection)
        // Kept for backward compatibility and "Main" unit selection
        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "unit_id")
        private Unit unit;

        // New Requirement: Multiple Unit Interests (Specific - Multiple Selections)
        @ManyToMany(fetch = FetchType.LAZY)
        @JoinTable(name = "lead_unit_interests", joinColumns = @JoinColumn(name = "lead_id"), inverseJoinColumns = @JoinColumn(name = "unit_id"))
        @Builder.Default
        private Set<Unit> interestedUnits = new HashSet<>();

        // Staffing
        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "assignee_id")
        private User assignee;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "created_by_id")
        private User createdByUser;

        @Column(nullable = false, updatable = false)
        private LocalDateTime createdAt;

        @Column(nullable = false)
        private LocalDateTime updatedAt;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "company_id", nullable = false)
        private Company company;
}