package com.goldbyte.citieye_server.citizen_profile.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Entity tracking minor vocational trade and artisan craft apprenticeships.
 */
@Getter
@Setter
@Entity
@Table(name = "child_vocational_trades", schema = "citizen_profile")
public class ChildVocationalTrade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 30)
    @Column(name = "citizen_code", nullable = false, unique = true, length = 30)
    private String citizenCode;

    @NotNull
    @Size(max = 150)
    @Column(name = "trade_type", nullable = false, length = 150)
    private String tradeType;

    @NotNull
    @Size(max = 255)
    @Column(name = "training_center_or_master_name", nullable = false, length = 255)
    private String trainingCenterOrMasterName;

    @NotNull
    @Size(max = 255)
    @Column(name = "center_address", nullable = false, length = 255)
    private String centerAddress;

    @NotNull
    @Column(name = "registration_date", nullable = false)
    private LocalDate registrationDate;

    @NotNull
    @Positive(message = "Duration in months must be greater than zero")
    @Column(name = "duration_in_months", nullable = false)
    private Integer durationInMonths;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

