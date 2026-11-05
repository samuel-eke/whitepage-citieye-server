package com.goldbyte.citieye_server.userauth.internal.service;

import com.goldbyte.citieye_server.userauth.internal.model.AdminUser;
import com.goldbyte.citieye_server.userauth.internal.model.CitizenAuthEntity;
import com.goldbyte.citieye_server.userauth.internal.model.enums.GenderType;
import com.goldbyte.citieye_server.userauth.internal.repo.AdminUserRepository;
import com.goldbyte.citieye_server.userauth.internal.repo.CitizenRegRepo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserAuthPublicServiceImplTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    @Mock
    private CitizenLifecycleService citizenLifecycleService;

    @Mock
    private CitizenRegRepo citizenRegRepo;

    @InjectMocks
    private UserAuthPublicServiceImpl userAuthPublicService;

    @Test
    @DisplayName("Resolves citizen gender from citizen registration repo")
    void testGetCitizenGender_fromCitizenRepo() {
        CitizenAuthEntity citizen = new CitizenAuthEntity();
        citizen.setCitizenCode("CTI-001");
        citizen.setGender(GenderType.female);

        when(citizenRegRepo.findFirstByCitizenCode("CTI-001")).thenReturn(Optional.of(citizen));

        Optional<String> gender = userAuthPublicService.getCitizenGender("CTI-001");

        assertTrue(gender.isPresent());
        assertEquals("FEMALE", gender.get());
    }

    @Test
    @DisplayName("Falls back to admin user repo for gender if not found in citizen repo")
    void testGetCitizenGender_fallbackToAdminRepo() {
        when(citizenRegRepo.findFirstByCitizenCode("ADM-001")).thenReturn(Optional.empty());

        AdminUser admin = new AdminUser();
        admin.setCitizenCode("ADM-001");
        admin.setGender(GenderType.male);

        when(adminUserRepository.findFirstByCitizenCode("ADM-001")).thenReturn(Optional.of(admin));

        Optional<String> gender = userAuthPublicService.getCitizenGender("ADM-001");

        assertTrue(gender.isPresent());
        assertEquals("MALE", gender.get());
    }

    @Test
    @DisplayName("Resolves citizen date of birth from citizen registration repo")
    void testGetCitizenDateOfBirth_fromCitizenRepo() {
        LocalDate dob = LocalDate.of(1995, 6, 15);
        CitizenAuthEntity citizen = new CitizenAuthEntity();
        citizen.setCitizenCode("CTI-001");
        citizen.setDateOfBirth(dob);

        when(citizenRegRepo.findFirstByCitizenCode("CTI-001")).thenReturn(Optional.of(citizen));

        Optional<LocalDate> result = userAuthPublicService.getCitizenDateOfBirth("CTI-001");

        assertTrue(result.isPresent());
        assertEquals(dob, result.get());
    }

    @Test
    @DisplayName("Minor or youth in grace period (< 18) is compliant without individual NIN")
    void testIsAdultNinCompliant_minorOrGracePeriod() {
        CitizenAuthEntity minor = new CitizenAuthEntity();
        minor.setCitizenCode("CTI-YOUTH-01");
        minor.setDateOfBirth(LocalDate.now().minusYears(16));
        minor.setNin(null); // No adult NIN yet (in 2-year grace period)

        when(citizenRegRepo.findFirstByCitizenCode("CTI-YOUTH-01")).thenReturn(Optional.of(minor));
        when(citizenLifecycleService.calculateAge(minor.getDateOfBirth())).thenReturn(16);

        boolean compliant = userAuthPublicService.isAdultNinCompliant("CTI-YOUTH-01");
        assertTrue(compliant);
    }

    @Test
    @DisplayName("Adult >= 18 with individual NIN is compliant")
    void testIsAdultNinCompliant_adultWithNin() {
        CitizenAuthEntity adult = new CitizenAuthEntity();
        adult.setCitizenCode("CTI-ADULT-01");
        adult.setDateOfBirth(LocalDate.now().minusYears(25));
        adult.setNin("12345678901");

        when(citizenRegRepo.findFirstByCitizenCode("CTI-ADULT-01")).thenReturn(Optional.of(adult));
        when(citizenLifecycleService.calculateAge(adult.getDateOfBirth())).thenReturn(25);

        boolean compliant = userAuthPublicService.isAdultNinCompliant("CTI-ADULT-01");
        assertTrue(compliant);
    }

    @Test
    @DisplayName("Adult >= 18 without individual NIN is non-compliant")
    void testIsAdultNinCompliant_adultWithoutNin() {
        CitizenAuthEntity adult = new CitizenAuthEntity();
        adult.setCitizenCode("CTI-ADULT-NONIN");
        adult.setDateOfBirth(LocalDate.now().minusYears(19));
        adult.setNin(null);

        when(citizenRegRepo.findFirstByCitizenCode("CTI-ADULT-NONIN")).thenReturn(Optional.of(adult));
        when(citizenLifecycleService.calculateAge(adult.getDateOfBirth())).thenReturn(19);

        boolean compliant = userAuthPublicService.isAdultNinCompliant("CTI-ADULT-NONIN");
        assertFalse(compliant);
    }
}
