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
public class UpdateBusinessTrackRequest {

    @NotNull(message = "hasBusiness flag is required")
    private Boolean hasBusiness;

    @Size(max = 255)
    private String businessName;

    @Size(max = 255)
    private String businessNature;

    private Boolean isCacRegistered;

    @Size(max = 100)
    private String cacRegistrationNumber;
}

