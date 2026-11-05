package com.goldbyte.citieye_server.education.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveAdultTertiaryProfileRequest {

    @NotBlank(message = "Institution name is required")
    @Size(max = 255, message = "Institution name cannot exceed 255 characters")
    private String institutionName;

    @NotBlank(message = "Institution type is required")
    @Size(max = 50, message = "Institution type cannot exceed 50 characters")
    private String institutionType; // FEDERAL, STATE, PRIVATE, POLYTECHNIC, COLLEGE_OF_EDUCATION, MONOTECHNIC

    @NotBlank(message = "Course of study is required")
    @Size(max = 255, message = "Course of study cannot exceed 255 characters")
    private String courseOfStudy;

    @NotNull(message = "Duration of course in years is required")
    @Positive(message = "Duration must be greater than 0")
    private Integer durationOfCourseYears;

    @NotBlank(message = "Current level is required")
    @Size(max = 50, message = "Current level cannot exceed 50 characters")
    private String currentLevel; // 100_LEVEL, 200_LEVEL, 300_LEVEL, 400_LEVEL, 500_LEVEL, 600_LEVEL, ND_1, ND_2, etc.

    @NotBlank(message = "Current semester is required")
    @Size(max = 30, message = "Current semester cannot exceed 30 characters")
    @Builder.Default
    private String currentSemester = "FIRST_SEMESTER";

    @NotBlank(message = "Academic session is required")
    @Size(max = 50, message = "Academic session cannot exceed 50 characters")
    private String academicSession; // e.g. "2025/2026"
}

