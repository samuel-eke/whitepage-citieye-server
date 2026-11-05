package com.goldbyte.citieye_server.education.internal.controller;

import com.goldbyte.citieye_server.education.internal.dto.AdultTertiaryProfileDto;
import com.goldbyte.citieye_server.education.internal.dto.SaveAdultTertiaryProfileRequest;
import com.goldbyte.citieye_server.education.internal.service.AdultTertiaryService;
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
class AdultEducationControllerTest {

    @Mock
    private AdultTertiaryService adultTertiaryService;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AdultEducationController controller;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("Authenticated citizen can retrieve tertiary profile")
    void testGetProfile_authenticated_success() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-ADULT-001");

        AdultTertiaryProfileDto mockDto = AdultTertiaryProfileDto.builder()
                .citizenCode("CTI-ADULT-001")
                .institutionName("University of Benin")
                .currentLevel("100_LEVEL")
                .currentSemester("FIRST_SEMESTER")
                .build();

        when(adultTertiaryService.getProfile("CTI-ADULT-001")).thenReturn(mockDto);

        ResponseEntity<AdultTertiaryProfileDto> response = controller.getProfile();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CTI-ADULT-001", response.getBody().getCitizenCode());
        verify(adultTertiaryService).getProfile("CTI-ADULT-001");
    }

    @Test
    @DisplayName("Unauthenticated caller receives 401 Unauthorized")
    void testGetProfile_unauthenticated_unauthorized() {
        when(securityContext.getAuthentication()).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getProfile());

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}

