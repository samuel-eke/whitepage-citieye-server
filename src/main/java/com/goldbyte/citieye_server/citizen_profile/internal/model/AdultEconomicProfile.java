package com.goldbyte.citieye_server.citizen_profile.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Entity tracking an adult citizen's multi-track economic status:
 * vocational training, enterprise/business ownership with CAC,
 * formal/informal employment or unemployment intervention path,
 * senior citizen retirement & elder care home placement interest,
 * and healthcare HMO coverage.
 */
@Getter
@Setter
@Entity
@Table(name = "adult_economic_profiles", schema = "citizen_profile")
public class AdultEconomicProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 50)
    @Column(name = "citizen_code", nullable = false, unique = true, length = 50)
    private String citizenCode;

    // Track A: Vocational Training
    @Column(name = "is_undergoing_vocational_training", nullable = false)
    private Boolean isUndergoingVocationalTraining = false;

    @Size(max = 255)
    @Column(name = "vocational_trade_kind", length = 255)
    private String vocationalTradeKind;

    @Size(max = 255)
    @Column(name = "vocational_center_name", length = 255)
    private String vocationalCenterName;

    @Size(max = 255)
    @Column(name = "vocational_center_location", length = 255)
    private String vocationalCenterLocation;

    @Column(name = "vocational_duration_months")
    private Integer vocationalDurationMonths;

    // Track B: Business Ownership & Enterprise
    @Column(name = "has_business", nullable = false)
    private Boolean hasBusiness = false;

    @Size(max = 255)
    @Column(name = "business_name", length = 255)
    private String businessName;

    @Size(max = 255)
    @Column(name = "business_nature", length = 255)
    private String businessNature;

    @Column(name = "is_cac_registered")
    private Boolean isCacRegistered = false;

    @Size(max = 100)
    @Column(name = "cac_registration_number", length = 100)
    private String cacRegistrationNumber;

    // Track C: Employment
    @Column(name = "is_employed", nullable = false)
    private Boolean isEmployed = false;

    @Size(max = 255)
    @Column(name = "employer_name", length = 255)
    private String employerName;

    @Size(max = 255)
    @Column(name = "employer_address", length = 255)
    private String employerAddress;

    @Size(max = 50)
    @Column(name = "nature_of_employment", length = 50)
    private String natureOfEmployment; // FULL_TIME, PART_TIME, CONTRACT, GIG_FREELANCE

    // Track D: Unemployment
    @Column(name = "is_unemployed", nullable = false)
    private Boolean isUnemployed = false;

    @Size(max = 50)
    @Column(name = "unemployed_desired_next_step", length = 50)
    private String unemployedDesiredNextStep; // SEARCH_FOR_JOBS, FUNDS_FOR_BUSINESS, CONTINUE_WITH_SCHOOL, VOCATIONAL_SKILL_ACQUISITION, OTHER

    @Column(name = "other_intervention_details", length = Integer.MAX_VALUE)
    private String otherInterventionDetails;

    // Track E: Senior Citizens, Retirement & Care Home
    @Column(name = "is_retired", nullable = false)
    private Boolean isRetired = false;

    @Size(max = 255)
    @Column(name = "pension_provider_name", length = 255)
    private String pensionProviderName;

    @Column(name = "interested_in_adult_care_home", nullable = false)
    private Boolean interestedInAdultCareHome = false;

    // Track F: Medical HMO Coverage
    @Column(name = "has_hmo", nullable = false)
    private Boolean hasHmo = false;

    @Size(max = 255)
    @Column(name = "hmo_provider_name", length = 255)
    private String hmoProviderName;

    @Size(max = 100)
    @Column(name = "hmo_policy_number", length = 100)
    private String hmoPolicyNumber;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

