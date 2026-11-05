package com.goldbyte.citieye_server.userauth.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * Request payload for transitioning a youth (age 16+) from minor status
 * by providing their own verified 11-digit Adult NIN.
 */
@Getter
@Setter
public class NinUpgradeRequest {

    @NotBlank(message = "NIN is required")
    @Pattern(regexp = "^\\d{11}$", message = "NIN must be exactly 11 numeric digits")
    private String nin;
}

