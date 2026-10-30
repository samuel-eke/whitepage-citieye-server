package com.goldbyte.citieye_server.health.internal.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goldbyte.citieye_server.health.internal.model.Hospital;
import com.goldbyte.citieye_server.health.internal.service.HospitalService;
import com.goldbyte.citieye_server.userauth.internal.service.JwtTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class HospitalControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private HospitalService hospitalService;

    @Test
    @DisplayName("Health Officer registers hospital within assigned jurisdiction (HTTP 201 Created)")
    void registerHospital_withinJurisdiction_success() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        HospitalController.HospitalRegistrationRequest request = new HospitalController.HospitalRegistrationRequest();
        request.setHospitalName("Oredo Maternal & Child Clinic");
        request.setHospitalType("PRIMARY_HEALTH_CENTER");
        request.setCategory("PUBLIC");
        request.setState("Edo");
        request.setLga("Oredo");
        request.setWard("Gra Ward");
        request.setAddress("45 Reservation Road, GRA, Benin City");
        request.setContactPhone("+2348055556666");
        request.setContactEmail("maternal.oredo@edohealth.gov.ng");
        request.setRegistrationNumber("ED/ORE/PHC/2026/001");
        request.setBedCapacity(30);
        request.setHasEmergencyServices(true);
        request.setHasMaternityServices(true);
        request.setHasAmbulanceServices(false);

        Hospital created = new Hospital();
        created.setId(10L);
        created.setHospitalName("Oredo Maternal & Child Clinic");
        created.setHospitalType("PRIMARY_HEALTH_CENTER");
        created.setCategory("PUBLIC");
        created.setState("Edo");
        created.setLga("Oredo");
        created.setAddress("45 Reservation Road, GRA, Benin City");
        created.setBedCapacity(30);
        created.setRegisteredByOfficerCode(officerCode);
        created.setIsActive(true);
        created.setCreatedAt(OffsetDateTime.now());

        when(hospitalService.registerHospital(any(Hospital.class), eq(officerCode), any()))
                .thenReturn(created);

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .header(HttpHeaders.AUTHORIZATION, officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.hospitalName").value("Oredo Maternal & Child Clinic"))
                .andExpect(jsonPath("$.hospitalType").value("PRIMARY_HEALTH_CENTER"))
                .andExpect(jsonPath("$.lga").value("Oredo"))
                .andExpect(jsonPath("$.bedCapacity").value(30))
                .andExpect(jsonPath("$.registeredByOfficerCode").value(officerCode));
    }

    @Test
    @DisplayName("Validation failure: Missing required fields on registration returns 400 Bad Request")
    void registerHospital_missingRequiredFields_badRequest() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        // Payload with missing hospitalName, missing LGA, missing address
        String invalidPayload = """
                {
                    "hospitalType": "GENERAL_HOSPITAL"
                }
                """;

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .header(HttpHeaders.AUTHORIZATION, officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Validation failure: Negative bed capacity returns 400 Bad Request")
    void registerHospital_negativeBeds_badRequest() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        String invalidPayload = """
                {
                    "hospitalName": "St. Luke Clinic",
                    "hospitalType": "CLINIC",
                    "lga": "Oredo",
                    "address": "12 Boundary Road",
                    "bedCapacity": -5
                }
                """;

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .header(HttpHeaders.AUTHORIZATION, officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Cross-jurisdiction isolation: Registering hospital outside assigned state returns 403 Forbidden")
    void registerHospital_crossJurisdiction_forbidden() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        HospitalController.HospitalRegistrationRequest request = new HospitalController.HospitalRegistrationRequest();
        request.setHospitalName("Kano State Specialist Hospital");
        request.setHospitalType("SPECIALIST_HOSPITAL");
        request.setState("Kano"); // Different state than assigned Edo
        request.setLga("Nasarawa");
        request.setAddress("Post Office Road, Kano");

        when(hospitalService.registerHospital(any(Hospital.class), eq(officerCode), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Forbidden. You can only register hospitals in your assigned state of residence: Edo"));

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .header(HttpHeaders.AUTHORIZATION, officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Duplicate registration: Registering duplicate hospital in same LGA returns 409 Conflict")
    void registerHospital_duplicate_conflict() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        HospitalController.HospitalRegistrationRequest request = new HospitalController.HospitalRegistrationRequest();
        request.setHospitalName("Central Hospital Benin");
        request.setHospitalType("GENERAL_HOSPITAL");
        request.setState("Edo");
        request.setLga("Oredo");
        request.setAddress("Sapele Road");

        when(hospitalService.registerHospital(any(Hospital.class), eq(officerCode), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT,
                        "A hospital with the name 'Central Hospital Benin' already exists in LGA: Oredo"));

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .header(HttpHeaders.AUTHORIZATION, officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("RBAC Isolation: Education officer attempting to register hospital receives 403 Forbidden")
    void registerHospital_educationOfficer_forbidden() throws Exception {
        String educationOfficerCode = "CIT-OFR-ED-ORE-000002";
        String educationOfficerToken = jwtTokenService.generateToken(educationOfficerCode,
                List.of("field_officer_education", "SUBMIT_EDUCATION_REPORT"));

        HospitalController.HospitalRegistrationRequest request = new HospitalController.HospitalRegistrationRequest();
        request.setHospitalName("Test Clinic");
        request.setHospitalType("CLINIC");
        request.setLga("Oredo");
        request.setAddress("Test Address");

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .header(HttpHeaders.AUTHORIZATION, educationOfficerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RBAC Isolation: Citizen role attempting to register hospital receives 403 Forbidden")
    void registerHospital_citizenRole_forbidden() throws Exception {
        String citizenCode = "CTI-ED-ORE-000123";
        String citizenToken = jwtTokenService.generateToken(citizenCode, List.of("citizen"));

        HospitalController.HospitalRegistrationRequest request = new HospitalController.HospitalRegistrationRequest();
        request.setHospitalName("Citizen Clinic");
        request.setHospitalType("CLINIC");
        request.setLga("Oredo");
        request.setAddress("Test Address");

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .header(HttpHeaders.AUTHORIZATION, citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Unauthenticated request to register hospital receives 401/403")
    void registerHospital_unauthenticated_rejected() throws Exception {
        HospitalController.HospitalRegistrationRequest request = new HospitalController.HospitalRegistrationRequest();
        request.setHospitalName("Public Hospital");
        request.setHospitalType("GENERAL_HOSPITAL");
        request.setLga("Oredo");
        request.setAddress("Test Address");

        mockMvc.perform(post("/api/field-officers/health/hospitals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Query hospitals within jurisdiction returns list of hospitals (HTTP 200 OK)")
    void getHospitals_withinJurisdiction_success() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        Hospital h1 = new Hospital();
        h1.setId(1L);
        h1.setHospitalName("Central Hospital Benin");
        h1.setHospitalType("GENERAL_HOSPITAL");
        h1.setState("Edo");
        h1.setLga("Oredo");

        when(hospitalService.getHospitals(eq("Oredo"), any(), any(), any(), eq(officerCode), any()))
                .thenReturn(List.of(h1));

        mockMvc.perform(get("/api/field-officers/health/hospitals?lga=Oredo")
                        .header(HttpHeaders.AUTHORIZATION, officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].hospitalName").value("Central Hospital Benin"))
                .andExpect(jsonPath("$[0].lga").value("Oredo"));
    }

    @Test
    @DisplayName("Get hospital by ID returns single hospital record (HTTP 200 OK)")
    void getHospitalById_success() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        Hospital hospital = new Hospital();
        hospital.setId(5L);
        hospital.setHospitalName("Stella Obasanjo Hospital");
        hospital.setHospitalType("GENERAL_HOSPITAL");
        hospital.setState("Edo");
        hospital.setLga("Ikpoba-Okha");

        when(hospitalService.getHospitalById(eq(5L), eq(officerCode), any()))
                .thenReturn(hospital);

        mockMvc.perform(get("/api/field-officers/health/hospitals/5")
                        .header(HttpHeaders.AUTHORIZATION, officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.hospitalName").value("Stella Obasanjo Hospital"));
    }

    @Test
    @DisplayName("Get hospital by ID returns 404 when hospital does not exist")
    void getHospitalById_notFound() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        when(hospitalService.getHospitalById(eq(999L), eq(officerCode), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Hospital not found with ID: 999"));

        mockMvc.perform(get("/api/field-officers/health/hospitals/999")
                        .header(HttpHeaders.AUTHORIZATION, officerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Update hospital modifies facility details successfully (HTTP 200 OK)")
    void updateHospital_success() throws Exception {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        String officerToken = jwtTokenService.generateToken(officerCode,
                List.of("field_officer_health", "SUBMIT_HEALTH_REPORT"));

        HospitalController.HospitalUpdateRequest request = new HospitalController.HospitalUpdateRequest();
        request.setBedCapacity(50);
        request.setHasEmergencyServices(true);
        request.setContactPhone("+2348099990000");

        Hospital updated = new Hospital();
        updated.setId(5L);
        updated.setHospitalName("Stella Obasanjo Hospital");
        updated.setBedCapacity(50);
        updated.setHasEmergencyServices(true);
        updated.setContactPhone("+2348099990000");

        when(hospitalService.updateHospital(eq(5L), any(Hospital.class), eq(officerCode), any()))
                .thenReturn(updated);

        mockMvc.perform(put("/api/field-officers/health/hospitals/5")
                        .header(HttpHeaders.AUTHORIZATION, officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.bedCapacity").value(50))
                .andExpect(jsonPath("$.hasEmergencyServices").value(true));
    }
}
