package com.latticematrix.matrixestate.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "units", uniqueConstraints = {
        // Enforces unique Unit Numbers within a Block.
        // If Block is NULL (Open Plot), enforces unique number in Property.
        @UniqueConstraint(columnNames = {"property_id", "block_id", "unit_number"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Unit extends AuditColumns {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String unitNumber;

    // --- NEW: Block Relationship ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "block_id")
    private Block block;

    @Column(name = "floor_number")
    private Integer floorNumber;

    @Column(length = 50)
    private String type;

    @Column(nullable = false)
    @Min(value = 0)
    private Double area;

    @Column(precision = 15, scale = 2)
    @DecimalMin(value = "0.0", inclusive = true)
    private BigDecimal price;

    @Column(length = 20)
    private String facing;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column
    private LocalDateTime bookingDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "property_id", nullable = false)
    private Property property;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booked_by_lead_id")
    private Lead bookedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;


    public String getBlockName() {
        return (block != null) ? block.getName() : null;
    }
}