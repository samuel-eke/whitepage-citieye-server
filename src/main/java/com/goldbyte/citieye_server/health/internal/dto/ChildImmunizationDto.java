package com.goldbyte.citieye_server.health.internal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChildImmunizationDto {
    private Long id;
    private String citizenCode;
    private String vaccineName;
    private LocalDate dateAdministered;
    private String facilityName;
    private String batchNumber;
    private String cardPhotoUrl;
    private OffsetDateTime createdAt;
}

