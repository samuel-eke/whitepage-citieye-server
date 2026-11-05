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
public class UpdateHmoTrackRequest {

    @NotNull(message = "hasHmo flag is required")
    private Boolean hasHmo;

    @Size(max = 255)
    private String hmoProviderName;

    @Size(max = 100)
    private String hmoPolicyNumber;
}

