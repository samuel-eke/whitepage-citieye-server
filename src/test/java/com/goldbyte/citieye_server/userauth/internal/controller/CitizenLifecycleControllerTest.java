package com.goldbyte.citieye_server.userauth.internal.controller;

import com.goldbyte.citieye_server.userauth.internal.dto.CitizenDependentDto;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenLifecycleStatusDto;
import com.goldbyte.citieye_server.userauth.internal.dto.NinUpgradeRequest;
import com.goldbyte.citieye_server.userauth.internal.service.CitizenLifecycleService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CitizenLifecycleControllerTest {

    @Mock
    private CitizenLifecycleService citizenLifecycleService;

    @InjectMocks
    private CitizenLifecycleController controller;

    private static final String MOCK_CITIZEN_CODE = "CITI-PARENT-100";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(
                new UsernamePasswordAuthenticationToken(MOCK_CITIZEN_CODE, null, Collections.emptyList()));
        SecurityContextHolder.setContext(securityContext);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testGetDependents_Authenticated_Success() {
        CitizenDependentDto child = CitizenDependentDto.builder()
                .citizenCode("CITI-CHILD-01")
                .firstName("Zainab")
                .lastName("Ibrahim")
                .dateOfBirth(LocalDate.now().minusYears(7))
                .age(7)
                .gender("FEMALE")
                .build();

        when(citizenLifecycleService.getDependents(MOCK_CITIZEN_CODE)).thenReturn(List.of(child));

        ResponseEntity<?> response = controller.getDependents();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody() instanceof List);
        List<?> list = (List<?>) response.getBody();
        assertEquals(1, list.size());
    }

    @Test
    void testGetDependents_Unauthenticated() {
        SecurityContextHolder.clearContext();

        ResponseEntity<?> response = controller.getDependents();

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void testUpgradeAdultNin_Success() {
        NinUpgradeRequest req = new NinUpgradeRequest();
        req.setNin("12345678901");

        when(citizenLifecycleService.upgradeAdultNin(MOCK_CITIZEN_CODE, "12345678901"))
                .thenReturn("mock.upgraded.jwt");

        ResponseEntity<?> response = controller.upgradeAdultNin(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody() instanceof Map);
        Map<?, ?> map = (Map<?, ?>) response.getBody();
        assertEquals("Adult NIN upgraded successfully", map.get("message"));
        assertEquals("mock.upgraded.jwt", map.get("data"));
    }

    @Test
    void testUpgradeAdultNin_Underage_BadRequest() {
        NinUpgradeRequest req = new NinUpgradeRequest();
        req.setNin("12345678901");

        when(citizenLifecycleService.upgradeAdultNin(MOCK_CITIZEN_CODE, "12345678901"))
                .thenThrow(new IllegalArgumentException("Citizen must be at least 16 years of age to upgrade to an adult NIN"));

        ResponseEntity<?> response = controller.upgradeAdultNin(req);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody() instanceof Map);
        Map<?, ?> map = (Map<?, ?>) response.getBody();
        assertTrue(map.get("message").toString().contains("at least 16 years"));
    }

    @Test
    void testGetLifecycleStatus_Success() {
        CitizenLifecycleStatusDto dto = CitizenLifecycleStatusDto.builder()
                .citizenCode(MOCK_CITIZEN_CODE)
                .age(35)
                .isMinor(false)
                .isInGracePeriod(false)
                .isAdult(true)
                .hasNin(true)
                .cohort("ADULT_MALE")
                .dependentsCount(2)
                .build();

        when(citizenLifecycleService.getLifecycleStatus(MOCK_CITIZEN_CODE)).thenReturn(dto);

        ResponseEntity<?> response = controller.getLifecycleStatus();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(dto, response.getBody());
    }
}

