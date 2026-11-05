package com.goldbyte.citieye_server.citizen_profile.internal.dto;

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
public class ChildVocationalTradeDto {
    private Long id;
    private String citizenCode;
    private String tradeType;
    private String trainingCenterOrMasterName;
    private String centerAddress;
    private LocalDate registrationDate;
    private Integer durationInMonths;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}

