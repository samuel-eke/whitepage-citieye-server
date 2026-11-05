package com.goldbyte.citieye_server.userauth.internal.controller;

import com.goldbyte.citieye_server.userauth.internal.model.AdminUser;
import com.goldbyte.citieye_server.userauth.internal.model.OfficerEmployment;
import com.goldbyte.citieye_server.userauth.internal.repo.AdminUserRepository;
import com.goldbyte.citieye_server.userauth.internal.repo.OfficerEmploymentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class OfficerRegistrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private OfficerEmploymentRepository officerEmploymentRepository;

    @Test
    @DisplayName("Health Officer: Register with employment = YES succeeds and persists all workplace details")
    public void testOfficerRegistration_healthSpecialty_employedYes() throws Exception {
        String requestBody = """
                {
                    "firstName": "Chidi",
                    "middleName": "Obinna",
                    "lastName": "Eze",
                    "email": "chidi.eze@citieye.gov.ng",
                    "phoneNumber": "08099887766",
                    "password": "securepassword123",
                    "nin": "98765432109",
                    "lga": "Oredo",
                    "gender": "male",
                    "address": "12 Hospital Road, Benin",
                    "stateOfResidence": "Edo",
                    "residenceLga": "Oredo",
                    "stateOfOrigin": "Edo",
                    "dateOfBirth": "1990-06-15",
                    "specialty": "medical",
                    "employment": {
                        "currentlyEmployed": true,
                        "role": "Medical Officer",
                        "workplaceName": "University of Benin Teaching Hospital",
                        "workplaceAddress": "Ugbowo Road, Benin City, Edo State"
                    }
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.citizenCode", startsWith("CIT-OFR-ED-ORE-")))
                .andExpect(jsonPath("$.specialty", is("MEDICAL")))
                .andExpect(jsonPath("$.userRole", is("field_officer_health")))
                .andExpect(jsonPath("$.employment.currentlyEmployed", is(true)))
                .andExpect(jsonPath("$.employment.role", is("Medical Officer")))
                .andExpect(jsonPath("$.employment.workplaceName", is("University of Benin Teaching Hospital")))
                .andExpect(jsonPath("$.employment.workplaceAddress", is("Ugbowo Road, Benin City, Edo State")))
                .andReturn();

        // Verify database persistence in both tables
        Optional<AdminUser> officerOpt = adminUserRepository.findFirstByEmail("chidi.eze@citieye.gov.ng");
        assertTrue(officerOpt.isPresent());
        AdminUser officer = officerOpt.get();

        Optional<OfficerEmployment> empOpt = officerEmploymentRepository.findByOfficerCode(officer.getCitizenCode());
        assertTrue(empOpt.isPresent());
        OfficerEmployment emp = empOpt.get();
        assertTrue(emp.getCurrentlyEmployed());
        assertEquals("Medical Officer", emp.getRole());
        assertEquals("University of Benin Teaching Hospital", emp.getWorkplaceName());
        assertEquals("Ugbowo Road, Benin City, Edo State", emp.getWorkplaceAddress());
        assertEquals(officer.getId(), emp.getOfficer().getId());
    }

    @Test
    @DisplayName("Health Officer: Register with employment = NO ignores supplied details and persists no workplace info")
    public void testOfficerRegistration_healthSpecialty_employedNo() throws Exception {
        String requestBody = """
                {
                    "firstName": "Osagie",
                    "lastName": "Ighodaro",
                    "email": "osagie.ighodaro@citieye.gov.ng",
                    "phoneNumber": "08099887755",
                    "password": "securepassword123",
                    "nin": "98765432108",
                    "lga": "Oredo",
                    "gender": "male",
                    "address": "14 Airport Road, Benin",
                    "stateOfResidence": "Edo",
                    "residenceLga": "Oredo",
                    "stateOfOrigin": "Edo",
                    "dateOfBirth": "1992-04-10",
                    "specialty": "health",
                    "employment": {
                        "currentlyEmployed": false,
                        "role": "Should Be Ignored",
                        "workplaceName": "Should Be Ignored",
                        "workplaceAddress": "Should Be Ignored"
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employment.currentlyEmployed", is(false)))
                .andExpect(jsonPath("$.employment.role").doesNotExist())
                .andExpect(jsonPath("$.employment.workplaceName").doesNotExist())
                .andExpect(jsonPath("$.employment.workplaceAddress").doesNotExist());

        Optional<AdminUser> officerOpt = adminUserRepository.findFirstByEmail("osagie.ighodaro@citieye.gov.ng");
        assertTrue(officerOpt.isPresent());

        Optional<OfficerEmployment> empOpt = officerEmploymentRepository.findByOfficerCode(officerOpt.get().getCitizenCode());
        assertTrue(empOpt.isPresent());
        OfficerEmployment emp = empOpt.get();
        assertFalse(emp.getCurrentlyEmployed());
        assertNull(emp.getRole(), "Role must not be persisted when currentlyEmployed is false");
        assertNull(emp.getWorkplaceName(), "Workplace name must not be persisted when currentlyEmployed is false");
        assertNull(emp.getWorkplaceAddress(), "Workplace address must not be persisted when currentlyEmployed is false");
    }

    @Test
    @DisplayName("Education Officer: Register with employment = YES succeeds")
    public void testOfficerRegistration_educationSpecialty_employedYes() throws Exception {
        String requestBody = """
                {
                    "firstName": "Amina",
                    "lastName": "Yusuf",
                    "email": "amina.yusuf@citieye.gov.ng",
                    "phoneNumber": "08011223344",
                    "password": "securepassword123",
                    "nin": "11223344556",
                    "lga": "Wuse",
                    "gender": "female",
                    "address": "45 School Lane, Abuja",
                    "stateOfResidence": "FCT",
                    "residenceLga": "Wuse",
                    "stateOfOrigin": "FCT",
                    "dateOfBirth": "1988-10-20",
                    "specialty": "education",
                    "employment": {
                        "currentlyEmployed": true,
                        "role": "Senior Education Officer / Teacher",
                        "workplaceName": "Government Secondary School Wuse",
                        "workplaceAddress": "Plot 24 Wuse Zone 3, Abuja"
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.citizenCode", startsWith("CIT-OFR-FC-WUS-")))
                .andExpect(jsonPath("$.userRole", is("field_officer_education")))
                .andExpect(jsonPath("$.employment.currentlyEmployed", is(true)))
                .andExpect(jsonPath("$.employment.role", is("Senior Education Officer / Teacher")))
                .andExpect(jsonPath("$.employment.workplaceName", is("Government Secondary School Wuse")))
                .andExpect(jsonPath("$.employment.workplaceAddress", is("Plot 24 Wuse Zone 3, Abuja")));

        Optional<AdminUser> officerOpt = adminUserRepository.findFirstByEmail("amina.yusuf@citieye.gov.ng");
        assertTrue(officerOpt.isPresent());

        Optional<OfficerEmployment> empOpt = officerEmploymentRepository.findByOfficerCode(officerOpt.get().getCitizenCode());
        assertTrue(empOpt.isPresent());
        OfficerEmployment emp = empOpt.get();
        assertTrue(emp.getCurrentlyEmployed());
        assertEquals("Senior Education Officer / Teacher", emp.getRole());
        assertEquals("Government Secondary School Wuse", emp.getWorkplaceName());
        assertEquals("Plot 24 Wuse Zone 3, Abuja", emp.getWorkplaceAddress());
    }

    @Test
    @DisplayName("Education Officer: Register with employment = NO succeeds with no details")
    public void testOfficerRegistration_educationSpecialty_employedNo() throws Exception {
        String requestBody = """
                {
                    "firstName": "Zainab",
                    "lastName": "Bello",
                    "email": "zainab.bello@citieye.gov.ng",
                    "phoneNumber": "08011223355",
                    "password": "securepassword123",
                    "nin": "11223344557",
                    "lga": "Wuse",
                    "gender": "female",
                    "address": "10 Broad Street, Abuja",
                    "stateOfResidence": "FCT",
                    "residenceLga": "Wuse",
                    "stateOfOrigin": "FCT",
                    "dateOfBirth": "1991-03-15",
                    "specialty": "education",
                    "employment": {
                        "currentlyEmployed": false
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employment.currentlyEmployed", is(false)))
                .andExpect(jsonPath("$.employment.role").doesNotExist());

        Optional<AdminUser> officerOpt = adminUserRepository.findFirstByEmail("zainab.bello@citieye.gov.ng");
        assertTrue(officerOpt.isPresent());

        Optional<OfficerEmployment> empOpt = officerEmploymentRepository.findByOfficerCode(officerOpt.get().getCitizenCode());
        assertTrue(empOpt.isPresent());
        assertFalse(empOpt.get().getCurrentlyEmployed());
        assertNull(empOpt.get().getRole());
    }

    @Test
    @DisplayName("Backward compatibility: Registration without employment object succeeds and creates no employment row")
    public void testOfficerRegistration_backwardCompatibility_noEmploymentObject() throws Exception {
        String requestBody = """
                {
                    "firstName": "Legacy",
                    "lastName": "Officer",
                    "email": "legacy.officer@citieye.gov.ng",
                    "phoneNumber": "08055667788",
                    "password": "securepassword123",
                    "nin": "55667788990",
                    "lga": "Ikeja",
                    "gender": "male",
                    "address": "50 Allen Avenue, Ikeja",
                    "stateOfResidence": "Lagos",
                    "residenceLga": "Ikeja",
                    "stateOfOrigin": "Lagos",
                    "dateOfBirth": "1985-05-20",
                    "specialty": "education"
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.citizenCode", startsWith("CIT-OFR-LA-IKE-")))
                .andExpect(jsonPath("$.employment").doesNotExist());

        Optional<AdminUser> officerOpt = adminUserRepository.findFirstByEmail("legacy.officer@citieye.gov.ng");
        assertTrue(officerOpt.isPresent());

        // Crucial test: No employment record is created (nullable/unknown state distinct from No)
        Optional<OfficerEmployment> empOpt = officerEmploymentRepository.findByOfficerCode(officerOpt.get().getCitizenCode());
        assertFalse(empOpt.isPresent(), "No employment row should be inserted for legacy/omitted employment requests");
    }

    @Test
    @DisplayName("Support JSON alias fields: employed, placeOfWork, placeOfWorkAddress")
    public void testOfficerRegistration_jsonAliases() throws Exception {
        String requestBody = """
                {
                    "firstName": "Kelechi",
                    "lastName": "Nwosu",
                    "email": "kelechi.nwosu@citieye.gov.ng",
                    "phoneNumber": "08077665544",
                    "password": "securepassword123",
                    "nin": "77665544332",
                    "lga": "Oredo",
                    "gender": "male",
                    "address": "15 Mission Road, Benin",
                    "stateOfResidence": "Edo",
                    "residenceLga": "Oredo",
                    "stateOfOrigin": "Edo",
                    "dateOfBirth": "1989-11-12",
                    "specialty": "medical",
                    "employment": {
                        "employed": true,
                        "title": "Chief Pharmacist",
                        "placeOfWork": "St. Philomena Hospital",
                        "placeOfWorkAddress": "Mission Road, Benin City"
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employment.currentlyEmployed", is(true)))
                .andExpect(jsonPath("$.employment.role", is("Chief Pharmacist")))
                .andExpect(jsonPath("$.employment.workplaceName", is("St. Philomena Hospital")))
                .andExpect(jsonPath("$.employment.workplaceAddress", is("Mission Road, Benin City")));
    }

    // ─── VALIDATION FAILURE TESTS ─────────────────────────────────────────────

    @Test
    @DisplayName("Validation failure: Health officer employed = true with missing role returns 400 with field error")
    public void testOfficerRegistration_health_missingRole_returns400() throws Exception {
        String requestBody = """
                {
                    "firstName": "David",
                    "lastName": "Mark",
                    "email": "david.mark@citieye.gov.ng",
                    "phoneNumber": "08012345678",
                    "password": "securepassword123",
                    "nin": "12345678901",
                    "lga": "Oredo",
                    "gender": "male",
                    "address": "12 Hospital Road, Benin",
                    "stateOfResidence": "Edo",
                    "residenceLga": "Oredo",
                    "stateOfOrigin": "Edo",
                    "dateOfBirth": "1990-01-01",
                    "specialty": "medical",
                    "employment": {
                        "currentlyEmployed": true,
                        "role": "   ",
                        "workplaceName": "Central Hospital",
                        "workplaceAddress": "Ring Road, Benin"
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Employment validation failed")))
                .andExpect(jsonPath("$.errors['employment.role']", containsString("medical practitioner")));
    }

    @Test
    @DisplayName("Validation failure: Education officer employed = true with missing workplace name returns 400")
    public void testOfficerRegistration_education_missingWorkplaceName_returns400() throws Exception {
        String requestBody = """
                {
                    "firstName": "Grace",
                    "lastName": "Danladi",
                    "email": "grace.danladi@citieye.gov.ng",
                    "phoneNumber": "08022334455",
                    "password": "securepassword123",
                    "nin": "22334455667",
                    "lga": "Wuse",
                    "gender": "female",
                    "address": "34 Abuja Way",
                    "stateOfResidence": "FCT",
                    "residenceLga": "Wuse",
                    "stateOfOrigin": "FCT",
                    "dateOfBirth": "1993-07-25",
                    "specialty": "education",
                    "employment": {
                        "currentlyEmployed": true,
                        "role": "Primary School Teacher",
                        "workplaceName": ""
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['employment.workplaceName']", containsString("institution or organisation name")));
    }

    @Test
    @DisplayName("Validation failure: Missing workplace address returns 400")
    public void testOfficerRegistration_missingWorkplaceAddress_returns400() throws Exception {
        String requestBody = """
                {
                    "firstName": "Ibrahim",
                    "lastName": "Sani",
                    "email": "ibrahim.sani@citieye.gov.ng",
                    "phoneNumber": "08033445566",
                    "password": "securepassword123",
                    "nin": "33445566778",
                    "lga": "Wuse",
                    "gender": "male",
                    "address": "12 Wuse Lane",
                    "stateOfResidence": "FCT",
                    "residenceLga": "Wuse",
                    "stateOfOrigin": "FCT",
                    "dateOfBirth": "1994-08-14",
                    "specialty": "education",
                    "employment": {
                        "currentlyEmployed": true,
                        "role": "Headmaster",
                        "workplaceName": "Community Primary School"
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['employment.workplaceAddress']", containsString("Place of work address is required")));
    }

    @Test
    @DisplayName("Validation failure: Missing currentlyEmployed flag in employment object returns 400")
    public void testOfficerRegistration_missingCurrentlyEmployedFlag_returns400() throws Exception {
        String requestBody = """
                {
                    "firstName": "Samuel",
                    "lastName": "Peters",
                    "email": "samuel.peters@citieye.gov.ng",
                    "phoneNumber": "08044556677",
                    "password": "securepassword123",
                    "nin": "44556677889",
                    "lga": "Oredo",
                    "gender": "male",
                    "address": "8 Benin Way",
                    "stateOfResidence": "Edo",
                    "residenceLga": "Oredo",
                    "stateOfOrigin": "Edo",
                    "dateOfBirth": "1991-09-09",
                    "specialty": "health",
                    "employment": {
                        "role": "Nurse"
                    }
                }
                """;

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['employment.currentlyEmployed']", containsString("Employment status declaration is required")));
    }

    @Test
    @DisplayName("Validation failure: Role exceeds length limit of 150 characters returns 400")
    public void testOfficerRegistration_roleExceedsLimit_returns400() throws Exception {
        String longRole = "A".repeat(151);
        String requestBody = """
                {
                    "firstName": "Paul",
                    "lastName": "Audu",
                    "email": "paul.audu@citieye.gov.ng",
                    "phoneNumber": "08055667711",
                    "password": "securepassword123",
                    "nin": "55667711223",
                    "lga": "Oredo",
                    "gender": "male",
                    "address": "15 Hospital Road",
                    "stateOfResidence": "Edo",
                    "residenceLga": "Oredo",
                    "stateOfOrigin": "Edo",
                    "dateOfBirth": "1992-05-12",
                    "specialty": "medical",
                    "employment": {
                        "currentlyEmployed": true,
                        "role": "%s",
                        "workplaceName": "City Hospital",
                        "workplaceAddress": "Ring Road, Benin"
                    }
                }
                """.formatted(longRole);

        mockMvc.perform(post("/api/auth/register/officer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['employment.role']", containsString("cannot exceed 150 characters")));
    }
}
