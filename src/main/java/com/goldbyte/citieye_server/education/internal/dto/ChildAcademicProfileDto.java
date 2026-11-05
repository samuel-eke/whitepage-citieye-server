package com.goldbyte.citieye_server.education.internal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChildAcademicProfileDto {
    private Long id;
    private String citizenCode;
    private String schoolName;
    private LocalDate enrollmentDate;
    private String currentClass;
    private Integer currentTerm;
    private String academicSession;
    private String schoolState;
    private String schoolLga;
    private List<Integer> completedTermsForSession;
    private Boolean isPromotionEligible;
    private List<ChildTermResultDto> termResults;
}

