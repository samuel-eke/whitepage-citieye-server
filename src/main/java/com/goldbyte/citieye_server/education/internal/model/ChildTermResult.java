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
 * Entity representing an uploaded self-reported term result for a child's academic session.
 * Unique constraint on (citizenCode, academicSession, classGrade, termNumber).
 */
@Getter
@Setter
@Entity
@Table(
    name = "child_term_results",
    schema = "education",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_child_term_result",
            columnNames = {"citizen_code", "academic_session", "class_grade", "term_number"}
        )
    }
)
public class ChildTermResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 30)
    @Column(name = "citizen_code", nullable = false, length = 30)
    private String citizenCode;

    @NotNull
    @Size(max = 20)
    @Column(name = "academic_session", nullable = false, length = 20)
    private String academicSession;

    @NotNull
    @Size(max = 30)
    @Column(name = "class_grade", nullable = false, length = 30)
    private String classGrade;

    @NotNull
    @Column(name = "term_number", nullable = false)
    private Integer termNumber;

    @NotNull
    @DecimalMin(value = "0.00", message = "Aggregate score cannot be less than 0.00")
    @DecimalMax(value = "100.00", message = "Aggregate score cannot exceed 100.00")
    @Column(name = "aggregate_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal aggregateScore;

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

