package com.goldbyte.citieye_server.education.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveChildAcademicProfileRequest {

    @NotBlank(message = "School name is required")
    @Size(max = 255, message = "School name cannot exceed 255 characters")
    private String schoolName;

    @NotNull(message = "Enrollment date is required")
    private LocalDate enrollmentDate;

    @NotBlank(message = "Current class is required")
    @Size(max = 30, message = "Current class cannot exceed 30 characters")
    private String currentClass;

    @NotNull(message = "Current term is required")
    @Builder.Default
    private Integer currentTerm = 1;

    @NotBlank(message = "Academic session is required")
    @Size(max = 20, message = "Academic session cannot exceed 20 characters")
    private String academicSession;

    @Size(max = 100)
    private String schoolState;

    @Size(max = 100)
    private String schoolLga;
}
