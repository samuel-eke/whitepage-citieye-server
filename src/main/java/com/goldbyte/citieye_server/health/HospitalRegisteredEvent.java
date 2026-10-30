package com.goldbyte.citieye_server.health;

import java.time.OffsetDateTime;

/**
 * Spring Modulith Application Event published when a hospital is registered by an officer.
 * Placed in the public root package of the health module.
 */
public class HospitalRegisteredEvent {
    private final Long hospitalId;
    private final String hospitalName;
    private final String hospitalType;
    private final String state;
    private final String lga;
    private final String officerCode;
    private final OffsetDateTime registeredAt;

    public HospitalRegisteredEvent(Long hospitalId, String hospitalName, String hospitalType,
                                   String state, String lga, String officerCode, OffsetDateTime registeredAt) {
        this.hospitalId = hospitalId;
        this.hospitalName = hospitalName;
        this.hospitalType = hospitalType;
        this.state = state;
        this.lga = lga;
        this.officerCode = officerCode;
        this.registeredAt = registeredAt;
    }

    public Long getHospitalId() {
        return hospitalId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public String getHospitalType() {
        return hospitalType;
    }

    public String getState() {
        return state;
    }

    public String getLga() {
        return lga;
    }

    public String getOfficerCode() {
        return officerCode;
    }

    public OffsetDateTime getRegisteredAt() {
        return registeredAt;
    }
}
