package com.latticematrix.matrixestate.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "states") // Matches your DB table
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class State {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;
}