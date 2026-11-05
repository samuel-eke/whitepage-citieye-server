package com.goldbyte.citieye_server.education.internal.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdvanceTermRequest {

    @NotNull(message = "Target term is required")
    @Min(value = 1, message = "Term must be 1, 2, or 3")
    @Max(value = 3, message = "Term must be 1, 2, or 3")
    private Integer targetTerm;
}
