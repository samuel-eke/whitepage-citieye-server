package com.goldbyte.citieye_server.citizen_profile.internal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdultEconomicProfileDto {
    private Long id;
    private String citizenCode;

    // Track A: Vocational Training
    private Boolean isUndergoingVocationalTraining;
    private String vocationalTradeKind;
    private String vocationalCenterName;
    private String vocationalCenterLocation;
    private Integer vocationalDurationMonths;

    // Track B: Business Ownership & Enterprise
    private Boolean hasBusiness;
    private String businessName;
    private String businessNature;
    private Boolean isCacRegistered;
    private String cacRegistrationNumber;

    // Track C: Employment
    private Boolean isEmployed;
    private String employerName;
    private String employerAddress;
    private String natureOfEmployment;

    // Track D: Unemployment
    private Boolean isUnemployed;
    private String unemployedDesiredNextStep;
    private String otherInterventionDetails;

    // Track E: Senior Citizens, Retirement & Care Home
    private Boolean isRetired;
    private String pensionProviderName;
    private Boolean interestedInAdultCareHome;

    // Track F: Medical HMO Coverage
    private Boolean hasHmo;
    private String hmoProviderName;
    private String hmoPolicyNumber;

    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}

