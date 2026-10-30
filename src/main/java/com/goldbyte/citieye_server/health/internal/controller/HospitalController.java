package com.goldbyte.citieye_server.health.internal.controller;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.goldbyte.citieye_server.health.internal.model.Hospital;
import com.goldbyte.citieye_server.health.internal.service.HospitalService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * REST controller for field officers to register and query hospitals/healthcare facilities.
 * Scoped to the health module and secured via SecurityConfig for field_officer_health,
 * agency_admin, and super_admin roles.
 */
@RestController
@RequestMapping("/api/field-officers/health/hospitals")
public class HospitalController {

    private final HospitalService hospitalService;

    public HospitalController(HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    private String getOfficerCode() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Please log in as a field officer.");
        }
        return auth.getName();
    }

    /**
     * Registers a new hospital facility.
     */
    @PostMapping
    public ResponseEntity<Hospital> registerHospital(@Valid @RequestBody HospitalRegistrationRequest request) {
        String officerCode = getOfficerCode();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        Hospital hospital = new Hospital();
        hospital.setHospitalName(request.getHospitalName() != null ? request.getHospitalName().trim() : request.getName().trim());
        hospital.setHospitalType(request.getHospitalType() != null ? request.getHospitalType().trim() : request.getType().trim());
        hospital.setCategory(request.getCategory() != null ? request.getCategory().trim() : "PUBLIC");
        hospital.setState(request.getState());
        hospital.setLga(request.getLga().trim());
        hospital.setWard(request.getWard());
        hospital.setAddress(request.getAddress().trim());
        hospital.setContactPhone(request.getContactPhone() != null ? request.getContactPhone() : request.getPhone());
        hospital.setContactEmail(request.getContactEmail() != null ? request.getContactEmail() : request.getEmail());
        hospital.setRegistrationNumber(request.getRegistrationNumber() != null ? request.getRegistrationNumber() : request.getFacilityCode());
        hospital.setBedCapacity(request.getBedCapacity() != null ? request.getBedCapacity() : request.getTotalBeds());
        hospital.setHasEmergencyServices(request.getHasEmergencyServices());
        hospital.setHasMaternityServices(request.getHasMaternityServices());
        hospital.setHasAmbulanceServices(request.getHasAmbulanceServices());

        Hospital created = hospitalService.registerHospital(hospital, officerCode, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Lists hospitals accessible within the officer's jurisdiction.
     */
    @GetMapping
    public ResponseEntity<List<Hospital>> getHospitals(
            @RequestParam(value = "lga", required = false) String lga,
            @RequestParam(value = "hospitalType", required = false) String hospitalType,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "query", required = false) String query) {
        String officerCode = getOfficerCode();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        List<Hospital> hospitals = hospitalService.getHospitals(lga, hospitalType, category, query, officerCode, auth);
        return ResponseEntity.ok(hospitals);
    }

    /**
     * Retrieves a single hospital by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Hospital> getHospitalById(@PathVariable Long id) {
        String officerCode = getOfficerCode();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        Hospital hospital = hospitalService.getHospitalById(id, officerCode, auth);
        return ResponseEntity.ok(hospital);
    }

    /**
     * Updates an existing hospital.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Hospital> updateHospital(
            @PathVariable Long id,
            @Valid @RequestBody HospitalUpdateRequest request) {
        String officerCode = getOfficerCode();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        Hospital updateDetails = new Hospital();
        if (request.getHospitalName() != null || request.getName() != null) {
            updateDetails.setHospitalName(request.getHospitalName() != null ? request.getHospitalName() : request.getName());
        }
        if (request.getHospitalType() != null || request.getType() != null) {
            updateDetails.setHospitalType(request.getHospitalType() != null ? request.getHospitalType() : request.getType());
        }
        if (request.getCategory() != null) {
            updateDetails.setCategory(request.getCategory());
        }
        if (request.getAddress() != null) {
            updateDetails.setAddress(request.getAddress());
        }
        if (request.getWard() != null) {
            updateDetails.setWard(request.getWard());
        }
        if (request.getContactPhone() != null || request.getPhone() != null) {
            updateDetails.setContactPhone(request.getContactPhone() != null ? request.getContactPhone() : request.getPhone());
        }
        if (request.getContactEmail() != null || request.getEmail() != null) {
            updateDetails.setContactEmail(request.getContactEmail() != null ? request.getContactEmail() : request.getEmail());
        }
        if (request.getRegistrationNumber() != null || request.getFacilityCode() != null) {
            updateDetails.setRegistrationNumber(request.getRegistrationNumber() != null ? request.getRegistrationNumber() : request.getFacilityCode());
        }
        if (request.getBedCapacity() != null || request.getTotalBeds() != null) {
            updateDetails.setBedCapacity(request.getBedCapacity() != null ? request.getBedCapacity() : request.getTotalBeds());
        }
        updateDetails.setHasEmergencyServices(request.getHasEmergencyServices());
        updateDetails.setHasMaternityServices(request.getHasMaternityServices());
        updateDetails.setHasAmbulanceServices(request.getHasAmbulanceServices());

        Hospital updated = hospitalService.updateHospital(id, updateDetails, officerCode, auth);
        return ResponseEntity.ok(updated);
    }

    // ─── DTOs ──────────────────────────────────────────────────────────────────

    @Getter
    @Setter
    public static class HospitalRegistrationRequest {
        @NotBlank(message = "Hospital name is required")
        @Size(max = 255, message = "Hospital name cannot exceed 255 characters")
        @JsonProperty("hospitalName")
        @JsonAlias({"name"})
        private String hospitalName;

        @NotBlank(message = "Hospital type is required")
        @Size(max = 100, message = "Hospital type cannot exceed 100 characters")
        @JsonProperty("hospitalType")
        @JsonAlias({"type", "facilityType"})
        private String hospitalType; // PRIMARY_HEALTH_CENTER, GENERAL_HOSPITAL, SPECIALIST_HOSPITAL, TEACHING_HOSPITAL, CLINIC, COTTAGE_HOSPITAL

        @Size(max = 50, message = "Category cannot exceed 50 characters")
        @JsonProperty("category")
        @JsonAlias({"ownership", "ownershipType"})
        private String category = "PUBLIC"; // PUBLIC, PRIVATE, FAITH_BASED, MILITARY, NGO

        @Size(max = 50, message = "State cannot exceed 50 characters")
        private String state;

        @NotBlank(message = "LGA is required")
        @Size(max = 100, message = "LGA cannot exceed 100 characters")
        private String lga;

        @Size(max = 100, message = "Ward cannot exceed 100 characters")
        private String ward;

        @NotBlank(message = "Physical address is required")
        private String address;

        @Size(max = 50, message = "Contact phone cannot exceed 50 characters")
        @JsonProperty("contactPhone")
        @JsonAlias({"phone", "phoneNumber"})
        private String contactPhone;

        @Email(message = "Invalid contact email format")
        @Size(max = 100, message = "Contact email cannot exceed 100 characters")
        @JsonProperty("contactEmail")
        @JsonAlias({"email"})
        private String contactEmail;

        @Size(max = 100, message = "Registration number cannot exceed 100 characters")
        @JsonProperty("registrationNumber")
        @JsonAlias({"facilityCode", "licenseNumber"})
        private String registrationNumber;

        @PositiveOrZero(message = "Bed capacity cannot be negative")
        @JsonProperty("bedCapacity")
        @JsonAlias({"totalBeds", "beds"})
        private Integer bedCapacity = 0;

        private Boolean hasEmergencyServices = false;
        private Boolean hasMaternityServices = false;
        private Boolean hasAmbulanceServices = false;

        // Backward compatibility getters
        public String getName() {
            return hospitalName;
        }

        public String getType() {
            return hospitalType;
        }

        public String getPhone() {
            return contactPhone;
        }

        public String getEmail() {
            return contactEmail;
        }

        public String getFacilityCode() {
            return registrationNumber;
        }

        public Integer getTotalBeds() {
            return bedCapacity;
        }
    }

    @Getter
    @Setter
    public static class HospitalUpdateRequest {
        @Size(max = 255, message = "Hospital name cannot exceed 255 characters")
        @JsonProperty("hospitalName")
        @JsonAlias({"name"})
        private String hospitalName;

        @Size(max = 100, message = "Hospital type cannot exceed 100 characters")
        @JsonProperty("hospitalType")
        @JsonAlias({"type", "facilityType"})
        private String hospitalType;

        @Size(max = 50, message = "Category cannot exceed 50 characters")
        @JsonProperty("category")
        @JsonAlias({"ownership", "ownershipType"})
        private String category;

        private String address;

        @Size(max = 100, message = "Ward cannot exceed 100 characters")
        private String ward;

        @Size(max = 50, message = "Contact phone cannot exceed 50 characters")
        @JsonProperty("contactPhone")
        @JsonAlias({"phone", "phoneNumber"})
        private String contactPhone;

        @Email(message = "Invalid contact email format")
        @Size(max = 100, message = "Contact email cannot exceed 100 characters")
        @JsonProperty("contactEmail")
        @JsonAlias({"email"})
        private String contactEmail;

        @Size(max = 100, message = "Registration number cannot exceed 100 characters")
        @JsonProperty("registrationNumber")
        @JsonAlias({"facilityCode", "licenseNumber"})
        private String registrationNumber;

        @PositiveOrZero(message = "Bed capacity cannot be negative")
        @JsonProperty("bedCapacity")
        @JsonAlias({"totalBeds", "beds"})
        private Integer bedCapacity;

        private Boolean hasEmergencyServices;
        private Boolean hasMaternityServices;
        private Boolean hasAmbulanceServices;

        public String getName() {
            return hospitalName;
        }

        public String getType() {
            return hospitalType;
        }

        public String getPhone() {
            return contactPhone;
        }

        public String getEmail() {
            return contactEmail;
        }

        public String getFacilityCode() {
            return registrationNumber;
        }

        public Integer getTotalBeds() {
            return bedCapacity;
        }
    }
}
