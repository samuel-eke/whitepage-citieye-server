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
public class LogImmunizationRequest {

    @NotBlank(message = "Vaccine name is required.")
    @Size(max = 100, message = "Vaccine name cannot exceed 100 characters.")
    private String vaccineName;

    @NotNull(message = "Date administered is required.")
    private LocalDate dateAdministered;

    @NotBlank(message = "Facility name is required.")
    @Size(max = 255, message = "Facility name cannot exceed 255 characters.")
    private String facilityName;

    @Size(max = 100, message = "Batch number cannot exceed 100 characters.")
    private String batchNumber;
}

