package com.goldbyte.citieye_server.fieldofficer.internal.controller;

import com.goldbyte.citieye_server.fieldofficer.internal.dto.AdminCitizenLifecycleViewDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminCitizenLifecycleControllerTest {

    @Mock
    private EntityManager em;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @Mock
    private Query query;

    @InjectMocks
    private AdminCitizenLifecycleController controller;

    private static final String CITIZEN_CODE = "CTI-SENIOR-001";

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("Admin retrieves full lifecycle profile including Senior Care Home preference")
    void testGetCitizenLifecycleProfile_adminSuccess() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("ADM-001");
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_super_admin"))).when(authentication).getAuthorities();

        // Mock auth query
        Object[] authRow = new Object[]{
                CITIZEN_CODE, "Emeka", "Okonkwo", "Eze", "08012345678", "emeka@example.com",
                Date.valueOf(LocalDate.now().minusYears(68)), "MALE", "Edo", "Edo", "Oredo", "Oredo",
                "12 Airport Road, Benin City", "11223344556", null, "2024-01-15T10:00:00Z"
        };

        Query authQuery = mock(Query.class);
        when(em.createNativeQuery(contains("FROM auth.users_auth"))).thenReturn(authQuery);
        when(authQuery.setParameter("code", CITIZEN_CODE)).thenReturn(authQuery);
        when(authQuery.getResultList()).thenReturn(Collections.singletonList(authRow));

        Query countQuery = mock(Query.class);
        when(em.createNativeQuery(contains("COUNT(*) FROM auth.users_auth"))).thenReturn(countQuery);
        when(countQuery.setParameter("nin", "11223344556")).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(0L);

        // Mock family query
        Object[] familyRow = new Object[]{"MARRIED", 1, true, 4};
        Query familyQuery = mock(Query.class);
        when(em.createNativeQuery(contains("FROM citizen_profile.adult_family_profiles"))).thenReturn(familyQuery);
        when(familyQuery.setParameter("code", CITIZEN_CODE)).thenReturn(familyQuery);
        when(familyQuery.getResultList()).thenReturn(Collections.singletonList(familyRow));

        // Mock economic query with Care Home placement flag
        Object[] econRow = new Object[]{
                false, null, null, null, null,
                false, null, null, false, null,
                false, null, null, null,
                false, null,
                true, "Stanbic IBTC Pension", true, // isRetired, PFA, interestedInAdultCareHome
                true, "Reliance HMO", "POL-998877"
        };
        Query econQuery = mock(Query.class);
        when(em.createNativeQuery(contains("FROM citizen_profile.adult_economic_profiles"))).thenReturn(econQuery);
        when(econQuery.setParameter("code", CITIZEN_CODE)).thenReturn(econQuery);
        when(econQuery.getResultList()).thenReturn(Collections.singletonList(econRow));

        // Mock maternal query
        Query matQuery = mock(Query.class);
        when(em.createNativeQuery(contains("FROM health.maternal_health_profiles"))).thenReturn(matQuery);
        when(matQuery.setParameter("code", CITIZEN_CODE)).thenReturn(matQuery);
        when(matQuery.getResultList()).thenReturn(Collections.emptyList());

        // Mock tertiary query
        Query tertQuery = mock(Query.class);
        when(em.createNativeQuery(contains("FROM education.adult_tertiary_profiles"))).thenReturn(tertQuery);
        when(tertQuery.setParameter("code", CITIZEN_CODE)).thenReturn(tertQuery);
        when(tertQuery.getResultList()).thenReturn(Collections.emptyList());

        Query childQuery = mock(Query.class);
        when(em.createNativeQuery(contains("FROM education.child_academic_profiles"))).thenReturn(childQuery);
        when(childQuery.setParameter("code", CITIZEN_CODE)).thenReturn(childQuery);
        when(childQuery.getResultList()).thenReturn(Collections.emptyList());

        ResponseEntity<AdminCitizenLifecycleViewDto> response = controller.getCitizenLifecycleProfile(CITIZEN_CODE);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        AdminCitizenLifecycleViewDto dto = response.getBody();
        assertNotNull(dto);
        assertEquals(CITIZEN_CODE, dto.getCitizenCode());
        assertEquals("Emeka Okonkwo Eze", dto.getFullName());
        assertEquals(68, dto.getAge());
        assertTrue(dto.getIsAdult());
        assertTrue(dto.getHasNin());
        assertFalse(dto.getIsNinRequired());
        assertEquals("MARRIED", dto.getMaritalStatus());
        assertEquals(1, dto.getNumberOfWives());
        assertTrue(dto.getIsRetired());
        assertEquals("Stanbic IBTC Pension", dto.getPensionProviderName());
        assertTrue(dto.getInterestedInAdultCareHome(), "Care home placement preference must be true for social welfare assessment");
    }

    @Test
    @DisplayName("Non-admin user is rejected with 403 Forbidden")
    void testGetCitizenLifecycleProfile_nonAdminForbidden() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("CITI-USER-01");
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_citizen"))).when(authentication).getAuthorities();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getCitizenLifecycleProfile(CITIZEN_CODE));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    @DisplayName("Unauthenticated request is rejected with 401 Unauthorized")
    void testGetCitizenLifecycleProfile_unauthenticated() {
        when(securityContext.getAuthentication()).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getCitizenLifecycleProfile(CITIZEN_CODE));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}

