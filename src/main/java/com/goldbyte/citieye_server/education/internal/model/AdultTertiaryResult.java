package com.goldbyte.citieye_server.education.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Entity tracking uploaded semester/session statements of results and transcripts
 * for adult tertiary students, used for academic progression gating.
 */
@Getter
@Setter
@Entity
@Table(name = "adult_tertiary_results", schema = "education",
        uniqueConstraints = @UniqueConstraint(name = "uq_adult_tertiary_result",
                columnNames = {"citizen_code", "academic_session", "academic_level", "semester"}))
public class AdultTertiaryResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 50)
    @Column(name = "citizen_code", nullable = false, length = 50)
    private String citizenCode;

    @NotNull
    @Size(max = 50)
    @Column(name = "academic_session", nullable = false, length = 50)
    private String academicSession;

    @NotNull
    @Size(max = 50)
    @Column(name = "academic_level", nullable = false, length = 50)
    private String academicLevel;

    @NotNull
    @Size(max = 30)
    @Column(name = "semester", nullable = false, length = 30)
    private String semester;

    @DecimalMin("0.00")
    @DecimalMax("7.00")
    @Column(name = "gpa", precision = 4, scale = 2)
    private BigDecimal gpa;

    @NotNull
    @Size(max = 500)
    @Column(name = "result_document_url", nullable = false, length = 500)
    private String resultDocumentUrl;

    @Column(name = "date_of_issuance")
    private LocalDate dateOfIssuance;

    @Column(name = "notes", length = Integer.MAX_VALUE)
    private String notes;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
}

