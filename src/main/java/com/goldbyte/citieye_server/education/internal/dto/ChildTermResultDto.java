package com.goldbyte.citieye_server.education.internal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChildTermResultDto {
    private Long id;
    private String citizenCode;
    private String academicSession;
    private String classGrade;
    private Integer termNumber;
    private BigDecimal aggregateScore;
    private String resultDocumentUrl;
    private LocalDate dateOfIssuance;
    private String notes;
    private OffsetDateTime createdAt;
}

