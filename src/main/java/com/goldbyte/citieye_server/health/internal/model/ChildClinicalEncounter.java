package com.goldbyte.citieye_server.health.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Entity representing hospital visits and clinical encounters logged for a child.
 */
@Getter
@Setter
@Entity
@Table(name = "child_clinical_encounters", schema = "health")
public class ChildClinicalEncounter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 30)
    @Column(name = "citizen_code", nullable = false, length = 30)
    private String citizenCode;

    @NotNull
    @Size(max = 255)
    @Column(name = "hospital_name", nullable = false, length = 255)
    private String hospitalName;

    @NotNull
    @Column(name = "visit_date", nullable = false)
    private LocalDate visitDate;

    @NotNull
    @Size(max = 255)
    @Column(name = "ailment", nullable = false, length = 255)
    private String ailment;

    @Column(name = "treatment_notes", length = Integer.MAX_VALUE)
    private String treatmentNotes;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
}

