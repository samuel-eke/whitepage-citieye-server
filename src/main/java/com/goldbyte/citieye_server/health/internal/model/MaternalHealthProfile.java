package com.goldbyte.citieye_server.health.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Normalized entity storing maternal health and antenatal care (ANC) records.
 * Decoupled entirely from marital status.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "maternal_health_profiles", schema = "health", indexes = {
        @Index(name = "idx_maternal_health_profiles_code", columnList = "citizen_code")
})
public class MaternalHealthProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 50)
    @Column(name = "citizen_code", nullable = false, unique = true, length = 50)
    private String citizenCode;

    @NotNull
    @ColumnDefault("false")
    @Column(name = "is_pregnant", nullable = false)
    private Boolean isPregnant;

    @Column(name = "has_started_antenatal")
    private Boolean hasStartedAntenatal;

    @Size(max = 255)
    @Column(name = "antenatal_hospital_name", length = 255)
    private String antenatalHospitalName;

    @Column(name = "estimated_due_date")
    private LocalDate estimatedDueDate;

    @Column(name = "trimester")
    private Integer trimester; // 1, 2, or 3

    @ColumnDefault("false")
    @Column(name = "high_risk_pregnancy_flag")
    private Boolean highRiskPregnancyFlag;

    @ColumnDefault("0")
    @Column(name = "anc_visits_count")
    private Integer ancVisitsCount;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

