package com.goldbyte.citieye_server.health.internal.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Detailed DTO representation of maternal health and antenatal care.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaternalHealthProfileDto {
    private Long id;
    private String citizenCode;
    private Boolean isPregnant;
    private Boolean hasStartedAntenatal;
    private String antenatalHospitalName;
    private LocalDate estimatedDueDate;
    private Integer trimester;
    private Boolean highRiskPregnancyFlag;
    private Integer ancVisitsCount;
    private String notes;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}

