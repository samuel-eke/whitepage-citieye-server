package com.goldbyte.citieye_server.userauth.internal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Response returned after successful officer registration")
public class OfficerRegResponse {
    @Schema(description = "User internal ID", example = "1")
    private Long id;

    @Schema(description = "Email address", example = "chidi.eze@citieye.gov.ng")
    private String email;

    @Schema(description = "Phone number", example = "08099887766")
    private String phoneNumber;

    @Schema(description = "National Identity Number", example = "98765432109")
    private String nin;

    @Schema(description = "First name", example = "Chidi")
    private String firstName;

    @Schema(description = "Middle name", example = "Obinna")
    private String middleName;

    @Schema(description = "Last name", example = "Eze")
    private String lastName;

    @Schema(description = "Gender", example = "male")
    private String gender;

    @Schema(description = "Address", example = "12 Hospital Road, Benin")
    private String address;

    @Schema(description = "State of residence", example = "Edo")
    private String stateOfResidence;

    @Schema(description = "State of origin", example = "Edo")
    private String stateOfOrigin;

    @Schema(description = "LGA of origin", example = "Oredo")
    private String lga;

    @Schema(description = "Residence LGA", example = "Oredo")
    private String residenceLga;

    @Schema(description = "Generated unique Citizen / Officer Code", example = "CIT-OFR-ED-ORE-000001")
    private String citizenCode;

    @Schema(description = "Assigned user role", example = "field_officer_health")
    private String userRole;

    @Schema(description = "Specialty string", example = "MEDICAL")
    private String specialty;

    @Schema(description = "Current employment details (if declared)", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private OfficerEmploymentDto employment;

    @Schema(description = "Access JWT token for immediate login upon registration")
    private String token;

    @Schema(description = "Status message", example = "Field Officer registered successfully")
    private String message;
}
