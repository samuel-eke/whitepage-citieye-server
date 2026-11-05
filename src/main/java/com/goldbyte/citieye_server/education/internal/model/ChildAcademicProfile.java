package com.goldbyte.citieye_server.education.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Entity representing active academic enrollment and current progression state
 * for a minor citizen (Nursery 1 through Senior Secondary 3).
 */
@Getter
@Setter
@Entity
@Table(name = "child_academic_profiles", schema = "education")
public class ChildAcademicProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 30)
    @Column(name = "citizen_code", nullable = false, unique = true, length = 30)
    private String citizenCode;

    @NotNull
    @Size(max = 255)
    @Column(name = "school_name", nullable = false, length = 255)
    private String schoolName;

    @NotNull
    @Column(name = "enrollment_date", nullable = false)
    private LocalDate enrollmentDate;

    @NotNull
    @Size(max = 30)
    @Column(name = "current_class", nullable = false, length = 30)
    private String currentClass;

    @NotNull
    @Column(name = "current_term", nullable = false)
    private Integer currentTerm = 1;

    @NotNull
    @Size(max = 20)
    @Column(name = "academic_session", nullable = false, length = 20)
    private String academicSession;

    @Size(max = 100)
    @Column(name = "school_state", length = 100)
    private String schoolState;

    @Size(max = 100)
    @Column(name = "school_lga", length = 100)
    private String schoolLga;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

