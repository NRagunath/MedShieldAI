package com.medshield.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "permissions", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "resourceType", "action" })
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name; // e.g., "READ_PATIENT_RECORD"

    @Column(nullable = false)
    private String resourceType; // PATIENT_RECORD, PRESCRIPTION, APPOINTMENT, etc.

    @Column(nullable = false)
    private String action; // READ, WRITE, DELETE, APPROVE, etc.

    private String description;
}
