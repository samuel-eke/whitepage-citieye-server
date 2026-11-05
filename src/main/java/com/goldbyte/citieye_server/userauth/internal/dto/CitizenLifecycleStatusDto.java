package com.goldbyte.citieye_server.userauth.internal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Snapshot of the citizen's demographic, age, cohort, and transition lifecycle status.
 */
@Getter
@Setter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CitizenLifecycleStatusDto {
    private String citizenCode;
    private Integer age;
    private LocalDate dateOfBirth;
    private String gender;
    private String cohort;
    private Boolean isMinor;
    private Boolean isInGracePeriod;
    private Boolean isAdult;
    private Boolean hasNin;
    private Boolean isNinRequired;
    private Boolean canUpdateAdultProfile;
    private String nin;
    private String parentNin;
    private Integer dependentsCount;
    private String transitionMessage;
    private String message;
}
