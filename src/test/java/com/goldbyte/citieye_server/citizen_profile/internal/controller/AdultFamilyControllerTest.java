package com.goldbyte.citieye_server.citizen_profile.internal.controller;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.AdultFamilyProfileDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.SaveAdultFamilyProfileRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.service.AdultFamilyService;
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
class AdultFamilyControllerTest {

    @Mock
    private AdultFamilyService familyService;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AdultFamilyController controller;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("Authenticated citizen can retrieve family profile")
    void testGetProfile_authenticated_success() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-MALE-001");

        AdultFamilyProfileDto mockDto = AdultFamilyProfileDto.builder()
                .citizenCode("CTI-MALE-001")
                .maritalStatus("MARRIED")
                .numberOfWives(2)
                .build();

        when(familyService.getProfile("CTI-MALE-001")).thenReturn(mockDto);

        ResponseEntity<AdultFamilyProfileDto> response = controller.getProfile();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("MARRIED", response.getBody().getMaritalStatus());
        assertEquals(2, response.getBody().getNumberOfWives());
    }

    @Test
    @DisplayName("Unauthenticated request to get profile throws 401 UNAUTHORIZED")
    void testGetProfile_unauthenticated_throwsUnauthorized() {
        when(securityContext.getAuthentication()).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getProfile());

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    @DisplayName("Authenticated citizen can save family profile")
    void testSaveProfile_authenticated_success() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-MALE-001");

        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("MARRIED")
                .numberOfWives(2)
                .hasChildren(true)
                .numberOfChildren(3)
                .build();

        AdultFamilyProfileDto mockDto = AdultFamilyProfileDto.builder()
                .citizenCode("CTI-MALE-001")
                .maritalStatus("MARRIED")
                .numberOfWives(2)
                .hasChildren(true)
                .numberOfChildren(3)
                .build();

        when(familyService.saveOrUpdateProfile(eq("CTI-MALE-001"), any(SaveAdultFamilyProfileRequest.class)))
                .thenReturn(mockDto);

        ResponseEntity<AdultFamilyProfileDto> response = controller.saveProfile(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(3, response.getBody().getNumberOfChildren());
    }
}

