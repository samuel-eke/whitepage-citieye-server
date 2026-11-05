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
public class UpdateEmploymentTrackRequest {

    private Boolean isEmployed;

    @Size(max = 255)
    private String employerName;

    @Size(max = 255)
    private String employerAddress;

    @Size(max = 50)
    private String natureOfEmployment; // FULL_TIME, PART_TIME, CONTRACT, GIG_FREELANCE

    private Boolean isUnemployed;

    @Size(max = 50)
    private String unemployedDesiredNextStep; // SEARCH_FOR_JOBS, FUNDS_FOR_BUSINESS, CONTINUE_WITH_SCHOOL, VOCATIONAL_SKILL_ACQUISITION, OTHER

    private String otherInterventionDetails;
}

