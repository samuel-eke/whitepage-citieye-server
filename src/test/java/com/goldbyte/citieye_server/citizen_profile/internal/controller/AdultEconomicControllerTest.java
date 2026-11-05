package com.goldbyte.citieye_server.citizen_profile.internal.controller;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.AdultEconomicProfileDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.SaveAdultEconomicProfileRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.service.AdultEconomicService;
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
class AdultEconomicControllerTest {

    @Mock
    private AdultEconomicService economicService;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AdultEconomicController controller;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("Authenticated citizen can retrieve economic profile")
    void testGetProfile_authenticated_success() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-ADULT-001");

        AdultEconomicProfileDto mockDto = AdultEconomicProfileDto.builder()
                .citizenCode("CTI-ADULT-001")
                .hasBusiness(true)
                .businessName("Apex Hub")
                .build();

        when(economicService.getProfile("CTI-ADULT-001")).thenReturn(mockDto);

        ResponseEntity<AdultEconomicProfileDto> response = controller.getProfile();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CTI-ADULT-001", response.getBody().getCitizenCode());
        verify(economicService).getProfile("CTI-ADULT-001");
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

