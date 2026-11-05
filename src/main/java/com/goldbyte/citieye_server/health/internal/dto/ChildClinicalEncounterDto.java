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
public class ChildClinicalEncounterDto {
    private Long id;
    private String citizenCode;
    private String hospitalName;
    private LocalDate visitDate;
    private String ailment;
    private String treatmentNotes;
    private OffsetDateTime createdAt;
}

