package com.latticematrix.matrixestate.entity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.CascadeType;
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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "properties")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Property extends AuditColumns {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column
    private String address;

    @Column(length = 1000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_id", nullable = false)
    private PropertyType type;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    // --- Location ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "state_id")
    private State state;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id")
    private City city;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    // --- Financials ---
    @Column(precision = 15, scale = 2)
    private BigDecimal basePrice;

    @Column(length = 20)
    private String areaUnit;

    @Column(length = 10)
    private String currency;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(nullable = false)
    @Builder.Default
    private boolean exclusive = false;

    // --- Relationships ---

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "property_managers", joinColumns = @JoinColumn(name = "property_id"), inverseJoinColumns = @JoinColumn(name = "manager_id"))
    @Builder.Default
    private Set<User> managers = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "property_associates", joinColumns = @JoinColumn(name = "property_id"), inverseJoinColumns = @JoinColumn(name = "associate_id"))
    @Builder.Default
    private Set<User> assignedAssociates = new HashSet<>();

    // --- NEW: BLOCKS RELATIONSHIP ---
    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Block> blocks = new ArrayList<>();

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Unit> units = new HashSet<>();

    // --- Helpers ---
    @JsonProperty("managerNames")
    public String getManagerNamesForJson() {
        if (managers == null || managers.isEmpty())
            return "";
        return managers.stream().map(User::getName).collect(Collectors.joining(", "));
    }
}