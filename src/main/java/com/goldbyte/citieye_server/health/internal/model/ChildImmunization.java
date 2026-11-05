package com.goldbyte.citieye_server.health.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Entity representing routine pediatric vaccinations administered under the EPI schedule.
 */
@Getter
@Setter
@Entity
@Table(name = "child_immunizations", schema = "health")
public class ChildImmunization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 30)
    @Column(name = "citizen_code", nullable = false, length = 30)
    private String citizenCode;

    @NotNull
    @Size(max = 100)
    @Column(name = "vaccine_name", nullable = false, length = 100)
    private String vaccineName;

    @NotNull
    @Column(name = "date_administered", nullable = false)
    private LocalDate dateAdministered;

    @NotNull
    @Size(max = 255)
    @Column(name = "facility_name", nullable = false, length = 255)
    private String facilityName;

    @Size(max = 100)
    @Column(name = "batch_number", length = 100)
    private String batchNumber;

    @Size(max = 500)
    @Column(name = "card_photo_url", length = 500)
    private String cardPhotoUrl;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
}

