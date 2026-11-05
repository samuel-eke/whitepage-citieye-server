package com.goldbyte.citieye_server.userauth.internal.service;

import com.goldbyte.citieye_server.userauth.FetchUserAuthoritiesEvent;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenDependentDto;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenLifecycleStatusDto;
import com.goldbyte.citieye_server.userauth.internal.model.CitizenAuthEntity;
import com.goldbyte.citieye_server.userauth.internal.model.enums.CitizenCohortType;
import com.goldbyte.citieye_server.userauth.internal.model.enums.GenderType;
import com.goldbyte.citieye_server.userauth.internal.model.enums.UserRole;
import com.goldbyte.citieye_server.userauth.internal.repo.CitizenRegRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class CitizenLifecycleServiceTest {

    @Mock
    private CitizenRegRepo citizenRegRepo;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private CitizenLifecycleService citizenLifecycleService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCalculateAge() {
        LocalDate dob = LocalDate.now().minusYears(15).minusMonths(2);
        assertEquals(15, citizenLifecycleService.calculateAge(dob));

        LocalDate dobAdult = LocalDate.now().minusYears(25);
        assertEquals(25, citizenLifecycleService.calculateAge(dobAdult));

        assertEquals(0, citizenLifecycleService.calculateAge(null));
    }

    @Test
    void testResolveCohortType() {
        // Minor (< 16)
        LocalDate minorDob = LocalDate.now().minusYears(10);
        assertEquals(CitizenCohortType.MINOR, citizenLifecycleService.resolveCohortType(minorDob, GenderType.male));
        assertEquals(CitizenCohortType.MINOR, citizenLifecycleService.resolveCohortType(minorDob, GenderType.female));

        // 16-17 Transitioning Adult
        LocalDate graceDob = LocalDate.now().minusYears(16);
        assertEquals(CitizenCohortType.TRANSITIONING_ADULT, citizenLifecycleService.resolveCohortType(graceDob, GenderType.male));
        assertEquals(CitizenCohortType.TRANSITIONING_ADULT, citizenLifecycleService.resolveCohortType(graceDob, GenderType.female));

        // Adult >= 18
        LocalDate adultDob = LocalDate.now().minusYears(22);
        assertEquals(CitizenCohortType.ADULT_MALE, citizenLifecycleService.resolveCohortType(adultDob, GenderType.male));
        assertEquals(CitizenCohortType.ADULT_FEMALE, citizenLifecycleService.resolveCohortType(adultDob, GenderType.female));
    }

    @Test
    void testValidateRegistrationAgeRules_MinorWithoutParentNin_Throws() {
        LocalDate minorDob = LocalDate.now().minusYears(12);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                citizenLifecycleService.validateRegistrationAgeRules(minorDob, null, null));
        assertTrue(ex.getMessage().contains("Parent/Guardian NIN is required"));
    }

    @Test
    void testValidateRegistrationAgeRules_MinorWithInvalidParentNin_Throws() {
        LocalDate minorDob = LocalDate.now().minusYears(12);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                citizenLifecycleService.validateRegistrationAgeRules(minorDob, null, "12345"));
        assertTrue(ex.getMessage().contains("Parent/Guardian NIN must be exactly 11 numeric digits"));
    }

    @Test
    void testValidateRegistrationAgeRules_MinorWithValidParentNin_Succeeds() {
        LocalDate minorDob = LocalDate.now().minusYears(12);

        assertDoesNotThrow(() ->
                citizenLifecycleService.validateRegistrationAgeRules(minorDob, null, "12345678901"));
    }

    @Test
    void testValidateRegistrationAgeRules_TransitionGracePeriod_Succeeds() {
        LocalDate graceDob = LocalDate.now().minusYears(16).minusMonths(3);

        // Can register with personal NIN
        when(citizenRegRepo.findFirstByNin("99887766554")).thenReturn(Optional.empty());
        assertDoesNotThrow(() ->
                citizenLifecycleService.validateRegistrationAgeRules(graceDob, "99887766554", null));

        // Or can register with Parent NIN under grace period
        assertDoesNotThrow(() ->
                citizenLifecycleService.validateRegistrationAgeRules(graceDob, null, "11223344556"));
    }

    @Test
    void testValidateRegistrationAgeRules_AdultWithoutNin_Throws() {
        LocalDate adultDob = LocalDate.now().minusYears(20);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                citizenLifecycleService.validateRegistrationAgeRules(adultDob, null, null));
        assertTrue(ex.getMessage().contains("National Identification Number (NIN) is required for adult"));
    }

    @Test
    void testValidateRegistrationAgeRules_AdultWithDuplicateNin_Throws() {
        LocalDate adultDob = LocalDate.now().minusYears(20);
        String nin = "12345678901";

        when(citizenRegRepo.findFirstByNin(nin)).thenReturn(Optional.of(new CitizenAuthEntity()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                citizenLifecycleService.validateRegistrationAgeRules(adultDob, nin, null));
        assertTrue(ex.getMessage().contains("NIN already registered"));
    }

    @Test
    void testGetDependents_1ToNMapping() {
        String parentCitizenCode = "CITI-PARENT-01";
        String parentNin = "12345678901";

        CitizenAuthEntity parent = new CitizenAuthEntity();
        parent.setCitizenCode(parentCitizenCode);
        parent.setNin(parentNin);
        when(citizenRegRepo.findFirstByCitizenCode(parentCitizenCode)).thenReturn(Optional.of(parent));

        CitizenAuthEntity child1 = new CitizenAuthEntity();
        child1.setCitizenCode("CITI-CHILD-01");
        child1.setFirstName("ChildOne");
        child1.setLastName("ParentSurname");
        child1.setDateOfBirth(LocalDate.now().minusYears(8));
        child1.setGender(GenderType.male);
        child1.setParentNin(parentNin);

        CitizenAuthEntity child2 = new CitizenAuthEntity();
        child2.setCitizenCode("CITI-CHILD-02");
        child2.setFirstName("ChildTwo");
        child2.setLastName("ParentSurname");
        child2.setDateOfBirth(LocalDate.now().minusYears(5));
        child2.setGender(GenderType.female);
        child2.setParentNin(parentNin);

        when(citizenRegRepo.findAllByParentNin(parentNin)).thenReturn(List.of(child1, child2));

        List<CitizenDependentDto> dependents = citizenLifecycleService.getDependents(parentCitizenCode);

        assertNotNull(dependents);
        assertEquals(2, dependents.size());
        assertEquals("CITI-CHILD-01", dependents.get(0).getCitizenCode());
        assertEquals(8, dependents.get(0).getAge());
        assertEquals("CITI-CHILD-02", dependents.get(1).getCitizenCode());
        assertEquals(5, dependents.get(1).getAge());
    }

    @Test
    void testUpgradeAdultNin_Success() {
        String citizenCode = "CITI-YOUTH-01";
        String newNin = "99887766554";

        CitizenAuthEntity youth = new CitizenAuthEntity();
        youth.setCitizenCode(citizenCode);
        youth.setDateOfBirth(LocalDate.now().minusYears(16).minusMonths(1));
        youth.setGender(GenderType.male);
        youth.setRole(UserRole.citizen);

        when(citizenRegRepo.findFirstByCitizenCode(citizenCode)).thenReturn(Optional.of(youth));
        when(citizenRegRepo.findFirstByNinAndCitizenCodeNot(newNin, citizenCode)).thenReturn(Optional.empty());
        when(jwtTokenService.generateCitizenToken(eq(youth), any())).thenReturn("mock.upgraded.jwt.token");

        String token = citizenLifecycleService.upgradeAdultNin(citizenCode, newNin);

        assertNotNull(token);
        assertEquals("mock.upgraded.jwt.token", token);
        assertEquals(newNin, youth.getNin());
        verify(citizenRegRepo, times(1)).save(youth);
    }

    @Test
    void testUpgradeAdultNin_Under16_Throws() {
        String citizenCode = "CITI-CHILD-01";
        String newNin = "99887766554";

        CitizenAuthEntity child = new CitizenAuthEntity();
        child.setCitizenCode(citizenCode);
        child.setDateOfBirth(LocalDate.now().minusYears(14));

        when(citizenRegRepo.findFirstByCitizenCode(citizenCode)).thenReturn(Optional.of(child));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                citizenLifecycleService.upgradeAdultNin(citizenCode, newNin));
        assertTrue(ex.getMessage().contains("Citizen must be at least 16 years of age"));
    }

    @Test
    void testGetLifecycleStatus() {
        String citizenCode = "CITI-ADULT-01";
        CitizenAuthEntity adult = new CitizenAuthEntity();
        adult.setCitizenCode(citizenCode);
        adult.setDateOfBirth(LocalDate.now().minusYears(30));
        adult.setGender(GenderType.male);
        adult.setNin("12345678901");

        when(citizenRegRepo.findFirstByCitizenCode(citizenCode)).thenReturn(Optional.of(adult));
        when(citizenRegRepo.countByParentNin("12345678901")).thenReturn(3L);

        CitizenLifecycleStatusDto status = citizenLifecycleService.getLifecycleStatus(citizenCode);

        assertNotNull(status);
        assertEquals(30, status.getAge());
        assertFalse(status.getIsMinor());
        assertFalse(status.getIsInGracePeriod());
        assertTrue(status.getIsAdult());
        assertTrue(status.getHasNin());
        assertFalse(status.getIsNinRequired());
        assertTrue(status.getCanUpdateAdultProfile());
        assertEquals("ADULT_MALE", status.getCohort());
        assertEquals(3, status.getDependentsCount());
        assertEquals("Adult citizen profile active", status.getTransitionMessage());
    }

    @Test
    void testGetLifecycleStatus_Age16GracePeriod() {
        String citizenCode = "CITI-GRACE-01";
        CitizenAuthEntity youth = new CitizenAuthEntity();
        youth.setCitizenCode(citizenCode);
        youth.setDateOfBirth(LocalDate.now().minusYears(16).minusMonths(6));
        youth.setGender(GenderType.male);
        youth.setNin(null); // In grace period, no adult NIN yet

        when(citizenRegRepo.findFirstByCitizenCode(citizenCode)).thenReturn(Optional.of(youth));

        CitizenLifecycleStatusDto status = citizenLifecycleService.getLifecycleStatus(citizenCode);

        assertNotNull(status);
        assertEquals(16, status.getAge());
        assertFalse(status.getIsMinor());
        assertTrue(status.getIsInGracePeriod());
        assertFalse(status.getIsAdult());
        assertFalse(status.getHasNin());
        assertFalse(status.getIsNinRequired());
        assertTrue(status.getCanUpdateAdultProfile());
        assertTrue(status.getTransitionMessage().contains("2-year grace period"));
    }

    @Test
    void testGetLifecycleStatus_Age18MandatoryNin() {
        String citizenCode = "CITI-ADULT-NONIN";
        CitizenAuthEntity adult = new CitizenAuthEntity();
        adult.setCitizenCode(citizenCode);
        adult.setDateOfBirth(LocalDate.now().minusYears(18).minusDays(10));
        adult.setGender(GenderType.female);
        adult.setNin(null); // Adult without personal NIN

        when(citizenRegRepo.findFirstByCitizenCode(citizenCode)).thenReturn(Optional.of(adult));

        CitizenLifecycleStatusDto status = citizenLifecycleService.getLifecycleStatus(citizenCode);

        assertNotNull(status);
        assertEquals(18, status.getAge());
        assertTrue(status.getIsAdult());
        assertFalse(status.getIsInGracePeriod());
        assertFalse(status.getHasNin());
        assertTrue(status.getIsNinRequired());
        assertFalse(status.getCanUpdateAdultProfile());
        assertTrue(status.getTransitionMessage().contains("Adult Action Required"));
    }
}

