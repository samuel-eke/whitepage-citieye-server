package com.goldbyte.citieye_server.education.internal.controller;

import com.goldbyte.citieye_server.education.internal.dto.ChildAcademicProfileDto;
import com.goldbyte.citieye_server.education.internal.dto.SaveChildAcademicProfileRequest;
import com.goldbyte.citieye_server.education.internal.service.ChildAcademicService;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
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

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChildEducationControllerTest {

    @Mock
    private ChildAcademicService childAcademicService;

    @Mock
    private UserAuthPublicService userAuthPublicService;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ChildEducationController controller;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("Authorized parent can access child academic profile")
    void testGetProfile_authorizedParent_success() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-PARENT-001");

        when(userAuthPublicService.isAuthorizedForChild("CTI-PARENT-001", "CTI-CHILD-001", authentication))
                .thenReturn(true);

        ChildAcademicProfileDto mockDto = ChildAcademicProfileDto.builder()
                .citizenCode("CTI-CHILD-001")
                .schoolName("Kings College")
                .currentClass("PRIMARY_4")
                .currentTerm(1)
                .build();

        when(childAcademicService.getProfile("CTI-CHILD-001")).thenReturn(mockDto);

        ResponseEntity<ChildAcademicProfileDto> response = controller.getProfile("CTI-CHILD-001");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CTI-CHILD-001", response.getBody().getCitizenCode());
        verify(childAcademicService).getProfile("CTI-CHILD-001");
    }

    @Test
    @DisplayName("Unauthorized caller receives 403 Forbidden")
    void testGetProfile_unauthorizedCaller_forbidden() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CTI-STRANGER-999");

        when(userAuthPublicService.isAuthorizedForChild("CTI-STRANGER-999", "CTI-CHILD-001", authentication))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getProfile("CTI-CHILD-001"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Not authorized"));
        verify(childAcademicService, never()).getProfile(anyString());
    }

    @Test
    @DisplayName("Unauthenticated caller receives 401 Unauthorized")
    void testGetProfile_unauthenticated_unauthorized() {
        when(securityContext.getAuthentication()).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getProfile("CTI-CHILD-001"));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}

