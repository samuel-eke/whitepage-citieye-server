package com.goldbyte.citieye_server.citizen_profile.internal.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateVocationalTrackRequest {

    @NotNull(message = "isUndergoingVocationalTraining flag is required")
    private Boolean isUndergoingVocationalTraining;

    @Size(max = 255)
    private String vocationalTradeKind;

    @Size(max = 255)
    private String vocationalCenterName;

    @Size(max = 255)
    private String vocationalCenterLocation;

    private Integer vocationalDurationMonths;
}

