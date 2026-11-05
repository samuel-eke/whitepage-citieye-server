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
public class AdvanceLevelRequest {

    @NotBlank(message = "Target level is required")
    @Size(max = 50, message = "Target level cannot exceed 50 characters")
    private String targetLevel; // e.g. 200_LEVEL, ND_2, HND_2

    @NotBlank(message = "Next academic session is required")
    @Size(max = 50, message = "Next academic session cannot exceed 50 characters")
    private String nextAcademicSession; // e.g. "2026/2027"
}

