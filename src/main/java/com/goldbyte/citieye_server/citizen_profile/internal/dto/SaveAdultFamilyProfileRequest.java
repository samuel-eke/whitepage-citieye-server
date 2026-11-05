package com.goldbyte.citieye_server.citizen_profile.internal.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Request payload for recording adult marital status and household demographics.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveAdultFamilyProfileRequest {

    @NotBlank(message = "Marital status is required")
    private String maritalStatus; // SINGLE, MARRIED, DIVORCED, WIDOWED

    @Min(value = 1, message = "Number of wives must be at least 1")
    private Integer numberOfWives; // Aggregate demographic count for married males

    private Boolean hasChildren;

    @Min(value = 0, message = "Number of children cannot be negative")
    private Integer numberOfChildren;
}

