package com.goldbyte.citieye_server.userauth.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;

@Getter
@Setter
@ToString(exclude = {"password", "nin", "employment"})
@Schema(description = "Registration payload for Field Officers")
public class OfficerRegRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 255, message = "First name cannot exceed 255 characters")
    @Schema(description = "Officer first name", example = "Chidi")
    private String firstName;

    @Size(max = 255, message = "Middle name cannot exceed 255 characters")
    @Schema(description = "Officer middle name", example = "Obinna")
    private String middleName;

    @NotBlank(message = "Last name is required")
    @Size(max = 255, message = "Last name cannot exceed 255 characters")
    @Schema(description = "Officer last name", example = "Eze")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 255, message = "Email cannot exceed 255 characters")
    @Schema(description = "Unique corporate/personal email address", example = "chidi.eze@citieye.gov.ng")
    private String email;

    @NotBlank(message = "Phone number is required")
    @Size(max = 20, message = "Phone number cannot exceed 20 characters")
    @Schema(description = "Contact phone number (11 digits)", example = "08099887766")
    private String phoneNumber;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @Schema(description = "Account password (min 8 characters)", example = "securepassword123")
    private String password;

    @NotBlank(message = "NIN is required")
    @Size(min = 11, max = 11, message = "NIN must be exactly 11 characters")
    @Schema(description = "National Identity Number (11 digits)", example = "98765432109")
    private String nin;

    @NotBlank(message = "LGA is required")
    @Size(max = 100, message = "LGA cannot exceed 100 characters")
    @Schema(description = "Local Government Area of origin", example = "Oredo")
    private String lga;

    @NotBlank(message = "Residence LGA is required")
    @Size(max = 100, message = "Residence LGA cannot exceed 100 characters")
    @Schema(description = "Local Government Area of residence/posting", example = "Oredo")
    private String residenceLga;

    @NotBlank(message = "Gender is required")
    @Size(max = 7, message = "Gender cannot exceed 7 characters")
    @Schema(description = "Gender (male or female)", example = "male")
    private String gender;

    @NotBlank(message = "Address is required")
    @Size(max = 255, message = "Address cannot exceed 255 characters")
    @Schema(description = "Residential address", example = "12 Hospital Road, Benin")
    private String address;

    @NotBlank(message = "State of residence is required")
    @Size(max = 255, message = "State of residence cannot exceed 255 characters")
    @Schema(description = "State of residence", example = "Edo")
    private String stateOfResidence;

    @NotBlank(message = "State of origin is required")
    @Size(max = 255, message = "State of origin cannot exceed 255 characters")
    @Schema(description = "State of origin", example = "Edo")
    private String stateOfOrigin;

    @NotNull(message = "Date of birth is required")
    @Schema(description = "Date of birth (YYYY-MM-DD)", example = "1990-06-15")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Specialty is required")
    @Size(max = 50, message = "Specialty cannot exceed 50 characters")
    @Schema(description = "Officer specialty (MEDICAL, HEALTH, EDUCATION, etc.)", example = "medical")
    private String specialty; // medical, education, hr, corporate_affairs, pension etc.

    @Valid
    @Schema(description = "Current employment declaration and details (optional for backward compatibility)", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private OfficerEmploymentDto employment;
}
