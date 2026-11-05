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
public class UpdateRetirementTrackRequest {

    @NotNull(message = "isRetired flag is required")
    private Boolean isRetired;

    @Size(max = 255)
    private String pensionProviderName;

    private Boolean interestedInAdultCareHome;
}

