package com.goldbyte.citieye_server.health.internal.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Entity representing a hospital or healthcare facility registered by health field officers.
 * Stores facility categorization, location (state, LGA, ward, address), contact details,
 * clinical service capacity (beds, emergency, maternity), and registering officer audit trail.
 */
@Getter
@Setter
@Entity
@Table(name = "hospitals", schema = "health")
public class Hospital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 255)
    @Column(name = "hospital_name", nullable = false, length = 255)
    @JsonProperty("hospitalName")
    @JsonAlias({"name"})
    private String hospitalName;

    @NotNull
    @Size(max = 100)
    @Column(name = "hospital_type", nullable = false, length = 100)
    @JsonProperty("hospitalType")
    @JsonAlias({"type", "facilityType"})
    private String hospitalType; // PRIMARY_HEALTH_CENTER, GENERAL_HOSPITAL, SPECIALIST_HOSPITAL, TEACHING_HOSPITAL, CLINIC, COTTAGE_HOSPITAL

    @NotNull
    @Size(max = 50)
    @Column(name = "category", nullable = false, length = 50)
    @JsonProperty("category")
    @JsonAlias({"ownership", "ownershipType"})
    private String category = "PUBLIC"; // PUBLIC, PRIVATE, FAITH_BASED, MILITARY, NGO

    @NotNull
    @Size(max = 50)
    @Column(name = "state", nullable = false, length = 50)
    private String state;

    @NotNull
    @Size(max = 100)
    @Column(name = "lga", nullable = false, length = 100)
    private String lga;

    @Size(max = 100)
    @Column(name = "ward", length = 100)
    private String ward;

    @NotNull
    @Column(name = "address", nullable = false, columnDefinition = "TEXT")
    private String address;

    @Size(max = 50)
    @Column(name = "contact_phone", length = 50)
    @JsonProperty("contactPhone")
    @JsonAlias({"phone", "phoneNumber"})
    private String contactPhone;

    @Size(max = 100)
    @Column(name = "contact_email", length = 100)
    @JsonProperty("contactEmail")
    @JsonAlias({"email"})
    private String contactEmail;

    @Size(max = 100)
    @Column(name = "registration_number", length = 100)
    @JsonProperty("registrationNumber")
    @JsonAlias({"facilityCode", "licenseNumber"})
    private String registrationNumber;

    @PositiveOrZero(message = "Bed capacity must be zero or positive")
    @Column(name = "bed_capacity")
    @JsonProperty("bedCapacity")
    @JsonAlias({"totalBeds", "beds"})
    private Integer bedCapacity = 0;

    @Column(name = "has_emergency_services")
    private Boolean hasEmergencyServices = false;

    @Column(name = "has_maternity_services")
    private Boolean hasMaternityServices = false;

    @Column(name = "has_ambulance_services")
    private Boolean hasAmbulanceServices = false;

    @NotNull
    @Size(max = 50)
    @Column(name = "registered_by_officer_code", nullable = false, length = 50)
    @JsonProperty("registeredByOfficerCode")
    @JsonAlias({"officerCode"})
    private String registeredByOfficerCode;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    // Backward-compatibility accessors
    @JsonProperty("name")
    public String getName() {
        return hospitalName;
    }

    public void setName(String name) {
        this.hospitalName = name;
    }

    @JsonProperty("type")
    public String getType() {
        return hospitalType;
    }

    public void setType(String type) {
        this.hospitalType = type;
    }
}
