package com.goldbyte.citieye_server.fieldofficer.internal.controller;

import com.goldbyte.citieye_server.analytics.internal.dto.PagedResult;
import com.goldbyte.citieye_server.fieldofficer.internal.dto.AdminCitizenLifecycleViewDto;
import com.goldbyte.citieye_server.fieldofficer.internal.dto.AdminDomainCitizenListItemDto;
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
                null, // unemployed_desired_next_step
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
        assertEquals("Emeka", dto.getFirstName());
        assertEquals("Okonkwo", dto.getMiddleName());
        assertEquals("Eze", dto.getLastName());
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

    @Test
    @DisplayName("Super Admin lists citizens with domain filters successfully")
    void testListDomainCitizens_superAdminSuccess() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("SUPER-001");
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_super_admin"))).when(authentication).getAuthorities();

        Query countQ = mock(Query.class);
        when(em.createNativeQuery(startsWith("SELECT COUNT(DISTINCT cs.citizen_code)"))).thenReturn(countQ);
        when(countQ.getSingleResult()).thenReturn(1L);

        Object[] domainRow = new Object[49];
        domainRow[0] = "CTI-LA-IKE-001";
        domainRow[1] = "Adebayo";
        domainRow[2] = "Babatunde";
        domainRow[3] = "Fashola";
        domainRow[4] = "08022223344";
        domainRow[5] = "adebayo@lagos.gov.ng";
        domainRow[6] = Date.valueOf(LocalDate.of(1990, 5, 12));
        domainRow[7] = 34;
        domainRow[8] = "MALE";
        domainRow[9] = "Lagos";
        domainRow[10] = "Lagos";
        domainRow[11] = "Ikeja";
        domainRow[12] = "Ikeja";
        domainRow[13] = "99887766554";
        domainRow[14] = "2024-02-01T08:00:00Z";
        domainRow[15] = "ADULT_MALE";

        domainRow[16] = "Undergraduate";
        domainRow[17] = "University of Lagos";
        domainRow[18] = "400 Level";
        domainRow[19] = "B.Sc";

        domainRow[20] = false;
        domainRow[21] = false;
        domainRow[22] = true;
        domainRow[23] = "Hygeia HMO";
        domainRow[24] = "HYG-1029";
        domainRow[25] = "O+";
        domainRow[26] = "AA";
        domainRow[27] = false;
        domainRow[28] = false;

        domainRow[29] = true;
        domainRow[30] = "Tech Corp";
        domainRow[31] = "Full-time";
        domainRow[32] = false;
        domainRow[33] = "";
        domainRow[34] = "";
        domainRow[35] = false;
        domainRow[36] = "";
        domainRow[37] = false;
        domainRow[38] = "";
        domainRow[39] = "";
        domainRow[40] = "";
        domainRow[41] = "200k-500k";
        domainRow[42] = "Technology";

        domainRow[43] = false;
        domainRow[44] = "Leadway Pensure";
        domainRow[45] = "PEN-123456";
        domainRow[46] = "1M-5M";
        domainRow[47] = 8;
        domainRow[48] = false;

        Query selectQ = mock(Query.class);
        when(em.createNativeQuery(startsWith("SELECT cs.citizen_code"))).thenReturn(selectQ);
        when(selectQ.setParameter(anyString(), any())).thenReturn(selectQ);
        when(selectQ.getResultList()).thenReturn(Collections.singletonList(domainRow));

        ResponseEntity<PagedResult<AdminDomainCitizenListItemDto>> response =
                controller.listDomainCitizens("education", "Adebayo", null, null, null, "Undergraduate",
                        null, null, null, null, null, null, null, null, null, null, null, 0, 20);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        PagedResult<AdminDomainCitizenListItemDto> page = response.getBody();
        assertNotNull(page);
        assertEquals(1, page.totalElements());
        assertEquals(1, page.content().size());

        AdminDomainCitizenListItemDto item = page.content().get(0);
        assertEquals("CTI-LA-IKE-001", item.getCitizenCode());
        assertEquals("Adebayo", item.getFirstName());
        assertEquals("Babatunde", item.getMiddleName());
        assertEquals("Fashola", item.getLastName());
        assertEquals("University of Lagos", item.getInstitutionName());
        assertEquals("Undergraduate", item.getEducationalLevel());
        assertEquals("employed", item.getEmploymentTrack());
        assertEquals("PENDING", item.getDisbursementStatus());
    }

    @Test
    @DisplayName("Agency Admin lists citizens with automatic state scoping")
    void testListDomainCitizens_agencyAdminStateScoped() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("cit-adm-000123");
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_agency_admin"))).when(authentication).getAuthorities();

        Query adminQuery = mock(Query.class);
        when(em.createNativeQuery(contains("FROM auth.admin_user"))).thenReturn(adminQuery);
        when(adminQuery.setParameter("code", "cit-adm-000123")).thenReturn(adminQuery);
        when(adminQuery.getResultList()).thenReturn(List.of("Lagos"));

        Query countQ = mock(Query.class);
        when(em.createNativeQuery(startsWith("SELECT COUNT(DISTINCT cs.citizen_code)"))).thenReturn(countQ);
        when(countQ.setParameter(anyString(), any())).thenReturn(countQ);
        when(countQ.getSingleResult()).thenReturn(0L);

        Query selectQ = mock(Query.class);
        when(em.createNativeQuery(startsWith("SELECT cs.citizen_code"))).thenReturn(selectQ);
        when(selectQ.setParameter(anyString(), any())).thenReturn(selectQ);
        when(selectQ.getResultList()).thenReturn(Collections.emptyList());

        ResponseEntity<PagedResult<AdminDomainCitizenListItemDto>> response =
                controller.listDomainCitizens("pension", null, null, null, null, null,
                        null, null, null, null, null, null, null, null, "under_pension", true, true, 0, 20);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        PagedResult<AdminDomainCitizenListItemDto> page = response.getBody();
        assertNotNull(page);
        assertEquals(0, page.totalElements());
        assertTrue(page.content().isEmpty());
    }

    @Test
    @DisplayName("Admin filters by chronicCondition using boolean expression without COALESCE type conflict")
    void testListDomainCitizens_chronicConditionFilter() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("SUPER-001");
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_super_admin"))).when(authentication).getAuthorities();

        org.mockito.ArgumentCaptor<String> sqlCaptor = org.mockito.ArgumentCaptor.forClass(String.class);

        Query countQ = mock(Query.class);
        when(em.createNativeQuery(startsWith("SELECT COUNT(DISTINCT cs.citizen_code)"))).thenReturn(countQ);
        when(countQ.setParameter(anyString(), any())).thenReturn(countQ);
        when(countQ.getSingleResult()).thenReturn(0L);

        Query selectQ = mock(Query.class);
        when(em.createNativeQuery(startsWith("SELECT cs.citizen_code"))).thenReturn(selectQ);
        when(selectQ.setParameter(anyString(), any())).thenReturn(selectQ);
        when(selectQ.getResultList()).thenReturn(Collections.emptyList());

        ResponseEntity<PagedResult<AdminDomainCitizenListItemDto>> response =
                controller.listDomainCitizens("health", null, null, null, null, null,
                        null, null, null, null, true, null, null, null, null, null, null, 0, 20);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        verify(em, atLeastOnce()).createNativeQuery(sqlCaptor.capture());
        for (String capturedSql : sqlCaptor.getAllValues()) {
            assertFalse(capturedSql.contains("COALESCE(cs.chronic_health_registry, cs.hypertension_diabetes_flag"),
                    "Query must not use COALESCE with mismatched varchar and boolean types");
            if (capturedSql.startsWith("SELECT cs.citizen_code")) {
                assertTrue(capturedSql.contains("AS chronic_condition"), "Projection must alias chronic_condition");
                assertTrue(capturedSql.contains(":chronicParam"), "WHERE clause must bind :chronicParam");
            }
        }
    }
}

