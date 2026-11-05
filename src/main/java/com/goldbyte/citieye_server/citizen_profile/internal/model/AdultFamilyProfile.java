package com.goldbyte.citieye_server.citizen_profile.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;

/**
 * Normalized entity storing adult marital status and family demographics
 * (accommodating monogamous and customary/Islamic polygamous structures).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "adult_family_profiles", schema = "citizen_profile", indexes = {
        @Index(name = "idx_adult_family_profiles_code", columnList = "citizen_code")
})
public class AdultFamilyProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 50)
    @Column(name = "citizen_code", nullable = false, unique = true, length = 50)
    private String citizenCode;

    @NotNull
    @Size(max = 20)
    @Column(name = "gender", nullable = false, length = 20)
    private String gender; // MALE, FEMALE

    @NotNull
    @Size(max = 30)
    @Column(name = "marital_status", nullable = false, length = 30)
    private String maritalStatus; // SINGLE, MARRIED, DIVORCED, WIDOWED

    @Column(name = "number_of_wives")
    private Integer numberOfWives; // Aggregate demographic count for married males (>= 1)

    @ColumnDefault("false")
    @Column(name = "has_children")
    private Boolean hasChildren;

    @ColumnDefault("0")
    @Column(name = "number_of_children")
    private Integer numberOfChildren;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

