package com.goldbyte.citieye_server.fieldofficer.internal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDate;

/**
 * High-fidelity domain citizen list item DTO for administrative listings across
 * Education, Health, HR & Jobs (including Business Affairs), and Pension domains.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminDomainCitizenListItemDto {

    // Identity & Core Demographics
    private String citizenCode;
    private String firstName;
    private String middleName;
    private String lastName;
    private String phoneNumber;
    private String email;
    private LocalDate dateOfBirth;
    private Integer age;
    private String gender;
    private String stateOfOrigin;
    private String stateOfResidence;
    private String lga;
    private String residenceLga;
    private String nin;
    private String registeredAt;
    private String cohortName;

    // Education Domain Fields
    private String educationalLevel;
    private String institutionName;
    private String currentClassGrade;
    private String highestAcademicQualification;

    // Health Domain Fields
    private Boolean isPregnant;
    private Boolean hasStartedAntenatal;
    private Boolean hasHmo;
    private String hmoProviderName;
    private String hmoPolicyNumber;
    private String bloodGroup;
    private String bloodGenotype;
    private Boolean chronicCondition;
    private Boolean emergencyRiskFlag;

    // HR & Jobs / Business Affairs Domain Fields
    private String employmentTrack; // "employed", "business", "vocational", "unemployed"
    private Boolean isEmployed;
    private String employerName;
    private String natureOfEmployment;
    private Boolean hasBusiness;
    private String businessName;
    private String businessNature;
    private Boolean isCacRegistered;
    private String cacRegistrationNumber;
    private Boolean isUndergoingVocationalTraining;
    private String tradeSkillKind;
    private String trainingCenterName;
    private String desiredNextStep;
    private String monthlyIncomeRange;
    private String industrySector;

    // Pension Domain Fields
    private Boolean isRetired;
    private String pensionProviderName;
    private String cpsPensionPin;
    private String pfaPensionBalanceRange;
    private Integer yearsOfService;
    private String disbursementStatus;
    private Boolean interestedInAdultCareHome;
}

