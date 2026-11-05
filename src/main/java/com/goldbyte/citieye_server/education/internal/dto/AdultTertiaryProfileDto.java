package com.goldbyte.citieye_server.education.internal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdultTertiaryProfileDto {
    private Long id;
    private String citizenCode;
    private String institutionName;
    private String institutionType;
    private String courseOfStudy;
    private Integer durationOfCourseYears;
    private String currentLevel;
    private String currentSemester;
    private String academicSession;
    private Boolean canAdvanceSemester;
    private Boolean canAdvanceLevel;
    private List<AdultTertiaryResultDto> results;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}

