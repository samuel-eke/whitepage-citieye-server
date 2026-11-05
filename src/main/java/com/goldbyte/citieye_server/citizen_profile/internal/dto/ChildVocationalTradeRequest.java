package com.goldbyte.citieye_server.citizen_profile.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChildVocationalTradeRequest {

    @NotBlank(message = "Trade type is required.")
    @Size(max = 150, message = "Trade type cannot exceed 150 characters.")
    private String tradeType;

    @NotBlank(message = "Training center or master name is required.")
    @Size(max = 255, message = "Training center name cannot exceed 255 characters.")
    private String trainingCenterOrMasterName;

    @NotBlank(message = "Center address is required.")
    @Size(max = 255, message = "Center address cannot exceed 255 characters.")
    private String centerAddress;

    @NotNull(message = "Registration date is required.")
    private LocalDate registrationDate;

    @NotNull(message = "Duration in months is required.")
    @Positive(message = "Duration in months must be greater than zero.")
    private Integer durationInMonths;
}

