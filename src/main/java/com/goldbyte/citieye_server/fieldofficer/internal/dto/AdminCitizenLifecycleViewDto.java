package com.goldbyte.citieye_server.fieldofficer.internal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDate;

/**
 * Consolidated aggregate DTO of a citizen's full identity, lifecycle transitions,
 * household demographics, senior welfare care home preferences, and healthcare status
 * for administrative and social welfare inspection.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminCitizenLifecycleViewDto {

    // Identity & Core Demographics
    private String citizenCode;
    private String fullName;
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
    private String address;
    private String nin;
    private String parentNin;
    private String registeredAt;
    private String cohortName;

    // Lifecycle & Milestone Transition Status
    private Boolean isMinor;
    private Boolean isInGracePeriod;
    private Boolean isAdult;
    private Boolean hasNin;
    private Boolean isNinRequired;
    private String transitionMessage;
    private Integer dependentsCount;

    // Household Demographics
    private String maritalStatus;
    private Integer numberOfWives; // Aggregate demographic count for married males
    private Boolean hasChildren;
    private Integer numberOfChildren;

    // Economic & Social Welfare
    private Boolean isUndergoingVocationalTraining;
    private String tradeSkillKind;
    private String trainingCenterName;
    private String trainingCenterLocation;
    private Integer trainingDurationMonths;

    private Boolean hasBusiness;
    private String businessName;
    private String businessNature;
    private Boolean isCacRegistered;
    private String cacRegistrationNumber;

    private Boolean isEmployed;
    private String employerName;
    private String employerAddress;
    private String natureOfEmployment;

    private Boolean isUnemployed;
    private String desiredNextStep;

    // Social Welfare Alert for Senior Citizens
    private Boolean isRetired;
    private String pensionProviderName;
    private Boolean interestedInAdultCareHome; // Critical field for social welfare assessment

    // Healthcare & HMO
    private Boolean hasHmo;
    private String hmoProviderName;
    private String hmoPolicyNumber;

    // Maternal Health & Antenatal Care (Females)
    private Boolean isPregnant;
    private Boolean hasStartedAntenatal;
    private String antenatalHospitalName;
    private LocalDate estimatedDueDate;
    private Integer trimester;
    private Boolean highRiskPregnancyFlag;
    private Integer ancVisitsCount;
    private String maternalNotes;

    // Education Summary
    private String currentClassGrade; // For minor students
    private String schoolName;
    private String tertiaryInstitutionName; // For tertiary students
    private String tertiaryInstitutionType;
    private String tertiaryCourseOfStudy;
    private String tertiaryCurrentLevel;
    private String tertiaryCurrentSemester;
    private String tertiaryAcademicSession;
}

