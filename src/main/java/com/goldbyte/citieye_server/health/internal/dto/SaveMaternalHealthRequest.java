package com.goldbyte.citieye_server.health.internal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

/**
 * Request payload for recording pregnancy and antenatal care (ANC) details.
 * Completely decoupled from marital status.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveMaternalHealthRequest {

    @NotNull(message = "isPregnant status is required")
    private Boolean isPregnant;

    private Boolean hasStartedAntenatal;

    private String antenatalHospitalName;

    private LocalDate estimatedDueDate;

    @Min(value = 1, message = "Trimester must be 1, 2, or 3")
    @Max(value = 3, message = "Trimester must be 1, 2, or 3")
    private Integer trimester;

    private Boolean highRiskPregnancyFlag;

    @Min(value = 0, message = "ANC visits count cannot be negative")
    private Integer ancVisitsCount;

    private String notes;
}

