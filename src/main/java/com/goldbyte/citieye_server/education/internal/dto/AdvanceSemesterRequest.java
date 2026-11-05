package com.goldbyte.citieye_server.education.internal.dto;

import jakarta.validation.constraints.NotBlank;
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
public class AdvanceSemesterRequest {

    @NotBlank(message = "Target semester is required")
    @Size(max = 30, message = "Target semester cannot exceed 30 characters")
    private String targetSemester; // SECOND_SEMESTER
}

