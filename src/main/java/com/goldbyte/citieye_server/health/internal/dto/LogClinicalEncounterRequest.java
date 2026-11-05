package com.goldbyte.citieye_server.health.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogClinicalEncounterRequest {

    @NotBlank(message = "Hospital name is required.")
    @Size(max = 255, message = "Hospital name cannot exceed 255 characters.")
    private String hospitalName;

    @NotNull(message = "Visit date is required.")
    private LocalDate visitDate;

    @NotBlank(message = "Ailment description is required.")
    @Size(max = 255, message = "Ailment cannot exceed 255 characters.")
    private String ailment;

    private String treatmentNotes;
}

