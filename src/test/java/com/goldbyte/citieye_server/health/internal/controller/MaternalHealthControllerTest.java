package com.goldbyte.citieye_server.health.internal.controller;

import com.goldbyte.citieye_server.health.internal.dto.MaternalHealthProfileDto;
import com.goldbyte.citieye_server.health.internal.dto.SaveMaternalHealthRequest;
import com.goldbyte.citieye_server.health.internal.service.MaternalHealthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MaternalHealthControllerTest {

    @Mock
    private MaternalHealthService maternalHealthService;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private MaternalHealthController controller;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("Authenticated citizen can retrieve maternal health profile")
    void testGetProfile_authenticated_success() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-FEMALE-001");

        MaternalHealthProfileDto mockDto = MaternalHealthProfileDto.builder()
                .citizenCode("CTI-FEMALE-001")
                .isPregnant(true)
                .hasStartedAntenatal(true)
                .antenatalHospitalName("Grace Medical Centre")
                .build();

        when(maternalHealthService.getProfile("CTI-FEMALE-001")).thenReturn(mockDto);

        ResponseEntity<MaternalHealthProfileDto> response = controller.getProfile();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().getIsPregnant());
        assertEquals("Grace Medical Centre", response.getBody().getAntenatalHospitalName());
    }

    @Test
    @DisplayName("Unauthenticated request throws 401 UNAUTHORIZED")
    void testGetProfile_unauthenticated_throwsUnauthorized() {
        when(securityContext.getAuthentication()).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getProfile());

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    @DisplayName("Authenticated citizen can save maternal health profile")
    void testSaveProfile_authenticated_success() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-FEMALE-001");

        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(true)
                .hasStartedAntenatal(false)
                .build();

        MaternalHealthProfileDto mockDto = MaternalHealthProfileDto.builder()
                .citizenCode("CTI-FEMALE-001")
                .isPregnant(true)
                .hasStartedAntenatal(false)
                .build();

        when(maternalHealthService.saveOrUpdateProfile(eq("CTI-FEMALE-001"), any(SaveMaternalHealthRequest.class)))
                .thenReturn(mockDto);

        ResponseEntity<MaternalHealthProfileDto> response = controller.saveProfile(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().getIsPregnant());
    }
}

