package com.goldbyte.citieye_server.education.internal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdultTertiaryResultDto {
    private Long id;
    private String citizenCode;
    private String academicSession;
    private String academicLevel;
    private String semester;
    private BigDecimal gpa;
    private String resultDocumentUrl;
    private LocalDate dateOfIssuance;
    private String notes;
    private OffsetDateTime createdAt;
}

