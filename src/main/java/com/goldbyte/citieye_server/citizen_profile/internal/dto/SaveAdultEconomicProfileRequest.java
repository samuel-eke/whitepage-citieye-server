package com.goldbyte.citieye_server.citizen_profile.internal.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveAdultEconomicProfileRequest {

    // Track A: Vocational Training
    @Builder.Default
    private Boolean isUndergoingVocationalTraining = false;

    @Size(max = 255)
    private String vocationalTradeKind;

    @Size(max = 255)
    private String vocationalCenterName;

    @Size(max = 255)
    private String vocationalCenterLocation;

    private Integer vocationalDurationMonths;

    // Track B: Business Ownership & Enterprise
    @Builder.Default
    private Boolean hasBusiness = false;

    @Size(max = 255)
    private String businessName;

    @Size(max = 255)
    private String businessNature;

    @Builder.Default
    private Boolean isCacRegistered = false;

    @Size(max = 100)
    private String cacRegistrationNumber;

    // Track C: Employment
    @Builder.Default
    private Boolean isEmployed = false;

    @Size(max = 255)
    private String employerName;

    @Size(max = 255)
    private String employerAddress;

    @Size(max = 50)
    private String natureOfEmployment; // FULL_TIME, PART_TIME, CONTRACT, GIG_FREELANCE

    // Track D: Unemployment
    @Builder.Default
    private Boolean isUnemployed = false;

    @Size(max = 50)
    private String unemployedDesiredNextStep; // SEARCH_FOR_JOBS, FUNDS_FOR_BUSINESS, CONTINUE_WITH_SCHOOL, VOCATIONAL_SKILL_ACQUISITION, OTHER

    private String otherInterventionDetails;

    // Track E: Senior Citizens, Retirement & Care Home
    @Builder.Default
    private Boolean isRetired = false;

    @Size(max = 255)
    private String pensionProviderName;

    @Builder.Default
    private Boolean interestedInAdultCareHome = false;

    // Track F: Medical HMO Coverage
    @Builder.Default
    private Boolean hasHmo = false;

    @Size(max = 255)
    private String hmoProviderName;

    @Size(max = 100)
    private String hmoPolicyNumber;
}

