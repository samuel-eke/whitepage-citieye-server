package com.goldbyte.citieye_server.education.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
public class PromoteClassRequest {

    @NotBlank(message = "Target class is required")
    @Size(max = 30, message = "Target class cannot exceed 30 characters")
    private String targetClass;

    @NotBlank(message = "Next academic session is required")
    @Size(max = 20, message = "Next academic session cannot exceed 20 characters")
    private String nextAcademicSession;
}
