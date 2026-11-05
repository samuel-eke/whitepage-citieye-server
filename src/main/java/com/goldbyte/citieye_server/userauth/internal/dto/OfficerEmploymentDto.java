package com.goldbyte.citieye_server.userauth.internal.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.goldbyte.citieye_server.userauth.internal.model.OfficerEmployment;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * DTO representing current employment details declared by a field officer.
 * Personal workplace details (workplace name, workplace address, current role)
 * are excluded from default logging/toString to safeguard personal data.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Officer current employment declaration and details")
public class OfficerEmploymentDto {

    @JsonProperty("currentlyEmployed")
    @JsonAlias({"employed", "isEmployed", "currently_employed"})
    @Schema(description = "Whether the officer is currently working in their professional specialty space (health/medical or education)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean currentlyEmployed;

    @Size(max = 150, message = "Role or title cannot exceed 150 characters")
    @JsonProperty("role")
    @JsonAlias({"currentRole", "title"})
    @Schema(description = "Current professional role or title (required when currentlyEmployed is true)", example = "Registered Nurse / Medical Officer")
    private String role;

    @Size(max = 255, message = "Workplace name cannot exceed 255 characters")
    @JsonProperty("workplaceName")
    @JsonAlias({"placeOfWork", "institutionName", "facilityName", "organisationName", "organizationName"})
    @Schema(description = "Place of work name (facility/institution/organisation name, required when currentlyEmployed is true)", example = "Central Specialist Hospital")
    private String workplaceName;

    @Size(max = 500, message = "Workplace address cannot exceed 500 characters")
    @JsonProperty("workplaceAddress")
    @JsonAlias({"placeOfWorkAddress", "address"})
    @Schema(description = "Physical address of place of work (required when currentlyEmployed is true)", example = "12 Hospital Road, Oredo, Benin City")
    private String workplaceAddress;

    @Override
    public String toString() {
        return "OfficerEmploymentDto(currentlyEmployed=" + currentlyEmployed + ")";
    }

    public static OfficerEmploymentDto fromEntity(OfficerEmployment entity) {
        if (entity == null) {
            return null;
        }
        return OfficerEmploymentDto.builder()
                .currentlyEmployed(entity.getCurrentlyEmployed())
                .role(entity.getRole())
                .workplaceName(entity.getWorkplaceName())
                .workplaceAddress(entity.getWorkplaceAddress())
                .build();
    }
}
