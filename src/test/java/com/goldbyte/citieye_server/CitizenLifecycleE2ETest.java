package com.goldbyte.citieye_server;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.AdultEconomicProfileDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.AdultFamilyProfileDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.SaveAdultEconomicProfileRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.SaveAdultFamilyProfileRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultEconomicProfile;
import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultFamilyProfile;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.AdultEconomicProfileRepository;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.AdultFamilyProfileRepository;
import com.goldbyte.citieye_server.citizen_profile.internal.service.AdultEconomicService;
import com.goldbyte.citieye_server.citizen_profile.internal.service.AdultFamilyService;
import com.goldbyte.citieye_server.education.internal.dto.ChildAcademicProfileDto;
import com.goldbyte.citieye_server.education.internal.dto.SaveChildAcademicProfileRequest;
import com.goldbyte.citieye_server.education.internal.model.ChildAcademicProfile;
import com.goldbyte.citieye_server.education.internal.model.ChildTermResult;
import com.goldbyte.citieye_server.education.internal.repo.ChildAcademicProfileRepository;
import com.goldbyte.citieye_server.education.internal.repo.ChildTermResultRepository;
import com.goldbyte.citieye_server.education.internal.service.ChildAcademicService;
import com.goldbyte.citieye_server.education.internal.service.FileStorageService;
import com.goldbyte.citieye_server.health.internal.dto.MaternalHealthProfileDto;
import com.goldbyte.citieye_server.health.internal.dto.SaveMaternalHealthRequest;
import com.goldbyte.citieye_server.health.internal.model.MaternalHealthProfile;
import com.goldbyte.citieye_server.health.internal.repo.MaternalHealthProfileRepository;
import com.goldbyte.citieye_server.health.internal.service.MaternalHealthService;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenLifecycleStatusDto;
import com.goldbyte.citieye_server.userauth.internal.model.CitizenAuthEntity;
import com.goldbyte.citieye_server.userauth.internal.model.enums.GenderType;
import com.goldbyte.citieye_server.userauth.internal.model.enums.UserRole;
import com.goldbyte.citieye_server.userauth.internal.repo.CitizenRegRepo;
import com.goldbyte.citieye_server.userauth.internal.service.CitizenLifecycleService;
import com.goldbyte.citieye_server.userauth.internal.service.JwtTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Complete End-to-End (E2E) acceptance test verifying the multi-stage citizen lifecycle journey:
 * 1. Minor Registration, Guardian Linking & Academic Progression Gating.
 * 2. Age-16 Milestone Notification with 2-Year Grace Period.
 * 3. Age-18 Hard NIN Gate & Direct Adult NIN Capture / Upgrade.
 * 4. Adult Multi-Track Demographics, Polygamous Household & Senior Welfare Care Home Placement.
 * 5. Decoupled Maternal Antenatal Care Tracking.
 */
@ExtendWith(MockitoExtension.class)
class CitizenLifecycleE2ETest {

    @Mock private CitizenRegRepo citizenRegRepo;
    @Mock private JwtTokenService jwtTokenService;
    @Mock private ChildAcademicProfileRepository childProfileRepo;
    @Mock private ChildTermResultRepository childTermResultRepo;
    @Mock private FileStorageService fileStorageService;
    @Mock private AdultEconomicProfileRepository economicProfileRepo;
    @Mock private AdultFamilyProfileRepository familyProfileRepo;
    @Mock private MaternalHealthProfileRepository maternalRepo;
    @Mock private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @Test
    @DisplayName("Complete E2E Citizen Lifecycle: Minor -> Age 16 Grace -> Age 18 NIN Gate -> Adult Tracks & Welfare")
    void testCompleteCitizenLifecycleJourney() {

        // =====================================================================
        // STAGE 1: Minor Registration (<16), Guardian Linking & Academic Gating
        // =====================================================================
        CitizenLifecycleService lifecycleService = new CitizenLifecycleService();
        org.springframework.test.util.ReflectionTestUtils.setField(lifecycleService, "citizenRegRepo", citizenRegRepo);
        org.springframework.test.util.ReflectionTestUtils.setField(lifecycleService, "jwtTokenService", jwtTokenService);
        org.springframework.test.util.ReflectionTestUtils.setField(lifecycleService, "eventPublisher", eventPublisher);

        LocalDate minorDob = LocalDate.now().minusYears(10);
        // Validates minor age rules: parent NIN required, personal NIN optional
        assertDoesNotThrow(() -> lifecycleService.validateRegistrationAgeRules(minorDob, null, "11223344556"));

        String childCode = "CITI-CH-100";
        CitizenAuthEntity child = new CitizenAuthEntity();
        child.setCitizenCode(childCode);
        child.setDateOfBirth(minorDob);
        child.setGender(GenderType.male);
        child.setParentNin("11223344556");
        child.setNin(null);
        child.setRole(UserRole.citizen);

        when(citizenRegRepo.findFirstByCitizenCode(childCode)).thenReturn(Optional.of(child));

        CitizenLifecycleStatusDto childStatus = lifecycleService.getLifecycleStatus(childCode);
        assertEquals(10, childStatus.getAge());
        assertTrue(childStatus.getIsMinor());
        assertFalse(childStatus.getIsInGracePeriod());
        assertFalse(childStatus.getIsAdult());
        assertFalse(childStatus.getCanUpdateAdultProfile());
        assertEquals("Minor dependent account (linked to parent/guardian NIN)", childStatus.getTransitionMessage());

        // Child Academic Gating (Gate 1: Sequential term advancement)
        ChildAcademicService childAcademicService = new ChildAcademicService(childProfileRepo, childTermResultRepo, fileStorageService);

        ChildAcademicProfile cap = new ChildAcademicProfile();
        cap.setId(10L);
        cap.setCitizenCode(childCode);
        cap.setSchoolName("Kings College, Lagos");
        cap.setEnrollmentDate(LocalDate.now().minusYears(2));
        cap.setCurrentClass("PRIMARY_4");
        cap.setCurrentTerm(1);
        cap.setAcademicSession("2025/2026");

        when(childProfileRepo.findByCitizenCode(childCode)).thenReturn(Optional.of(cap));
        when(childTermResultRepo.findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc(childCode))
                .thenReturn(new ArrayList<>());

        // Gate 1: Advancing to Term 2 without Term 1 result is BLOCKED
        ResponseStatusException gate1Ex = assertThrows(ResponseStatusException.class,
                () -> childAcademicService.advanceTerm(childCode, 2));
        assertTrue(gate1Ex.getReason().contains("Term advancement blocked"));

        // Upload Term 1 Result
        when(fileStorageService.storeFile(any())).thenReturn("http://files/term1_card.pdf");
        when(childTermResultRepo.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(childCode, "2025/2026", "PRIMARY_4", 1))
                .thenReturn(Optional.empty());
        when(childTermResultRepo.save(any(ChildTermResult.class))).thenAnswer(i -> i.getArgument(0));

        MockMultipartFile file = new MockMultipartFile("file", "report.pdf", "application/pdf", new byte[]{1, 2, 3});
        childAcademicService.submitTermResult(childCode, 1, new BigDecimal("82.5"), file, LocalDate.now(), "Good");

        // Term 1 uploaded: Now Gate 1 allows advancing to Term 2
        ChildTermResult r1 = new ChildTermResult();
        r1.setAcademicSession("2025/2026");
        r1.setClassGrade("PRIMARY_4");
        r1.setTermNumber(1);
        when(childTermResultRepo.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(childCode, "2025/2026", "PRIMARY_4", 1))
                .thenReturn(Optional.of(r1));
        when(childTermResultRepo.findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc(childCode))
                .thenReturn(List.of(r1));

        ChildAcademicProfileDto advancedProfile = childAcademicService.advanceTerm(childCode, 2);
        assertEquals(2, advancedProfile.getCurrentTerm());

        // Gate 2: Class Promotion blocked unless all 3 terms are uploaded
        ResponseStatusException gate2Ex = assertThrows(ResponseStatusException.class,
                () -> childAcademicService.promoteClass(childCode, "PRIMARY_5", "2026/2027"));
        assertTrue(gate2Ex.getReason().contains("Promotion blocked"));

        // =====================================================================
        // STAGE 2: Milestone Transition at Age 16 (2-Year Grace Period)
        // =====================================================================
        String youthCode = "CITI-YOUTH-200";
        LocalDate youthDob = LocalDate.now().minusYears(16).minusMonths(3);
        CitizenAuthEntity youth = new CitizenAuthEntity();
        youth.setCitizenCode(youthCode);
        youth.setDateOfBirth(youthDob);
        youth.setGender(GenderType.male);
        youth.setParentNin("11223344556");
        youth.setNin(null); // Still on parent NIN, no personal adult NIN yet
        youth.setRole(UserRole.citizen);

        when(citizenRegRepo.findFirstByCitizenCode(youthCode)).thenReturn(Optional.of(youth));

        CitizenLifecycleStatusDto youthStatus = lifecycleService.getLifecycleStatus(youthCode);
        assertEquals(16, youthStatus.getAge());
        assertFalse(youthStatus.getIsMinor());
        assertTrue(youthStatus.getIsInGracePeriod(), "Youth age 16-17 must be in 2-year grace period");
        assertFalse(youthStatus.getIsAdult());
        assertFalse(youthStatus.getIsNinRequired(), "NIN is not strictly mandatory during 2-year grace period");
        assertTrue(youthStatus.getCanUpdateAdultProfile(), "Youth in grace period is permitted to update adult tracks");
        assertTrue(youthStatus.getTransitionMessage().contains("2-year grace period"));

        // =====================================================================
        // STAGE 3: Turning 18 (Hard NIN Enforcement Gate) & Direct NIN Upgrade
        // =====================================================================
        String adultCode = "CITI-ADULT-300";
        LocalDate adultDob = LocalDate.now().minusYears(18).minusDays(5);
        CitizenAuthEntity adultWithoutNin = new CitizenAuthEntity();
        adultWithoutNin.setCitizenCode(adultCode);
        adultWithoutNin.setDateOfBirth(adultDob);
        adultWithoutNin.setGender(GenderType.male);
        adultWithoutNin.setParentNin("11223344556");
        adultWithoutNin.setNin(null); // Adult without individual NIN
        adultWithoutNin.setRole(UserRole.citizen);

        when(citizenRegRepo.findFirstByCitizenCode(adultCode)).thenReturn(Optional.of(adultWithoutNin));

        CitizenLifecycleStatusDto adultStatusNoNin = lifecycleService.getLifecycleStatus(adultCode);
        assertEquals(18, adultStatusNoNin.getAge());
        assertTrue(adultStatusNoNin.getIsAdult());
        assertFalse(adultStatusNoNin.getIsInGracePeriod());
        assertFalse(adultStatusNoNin.getHasNin());
        assertTrue(adultStatusNoNin.getIsNinRequired(), "At age 18, individual adult NIN becomes mandatory");
        assertFalse(adultStatusNoNin.getCanUpdateAdultProfile());
        assertTrue(adultStatusNoNin.getTransitionMessage().contains("Adult Action Required"));

        // Mock UserAuthPublicService
        UserAuthPublicService userAuthPublicService = mock(UserAuthPublicService.class);
        when(userAuthPublicService.isAdultNinCompliant(adultCode)).thenReturn(false);

        // Attempting to save adult economic profile without Adult NIN is strictly blocked (400 Bad Request)
        AdultEconomicService economicService = new AdultEconomicService(economicProfileRepo, userAuthPublicService);
        SaveAdultEconomicProfileRequest econReq = SaveAdultEconomicProfileRequest.builder()
                .hasBusiness(false)
                .isEmployed(false)
                .isUnemployed(false)
                .isRetired(false)
                .hasHmo(false)
                .build();

        ResponseStatusException ninEx = assertThrows(ResponseStatusException.class,
                () -> economicService.saveOrUpdateProfile(adultCode, econReq));
        assertTrue(ninEx.getReason().contains("NIN required: Citizens aged 18 and older"));

        // Citizen performs Direct Adult NIN Upgrade
        String adultNin = "99887766554";
        when(citizenRegRepo.findFirstByNinAndCitizenCodeNot(adultNin, adultCode)).thenReturn(Optional.empty());
        when(jwtTokenService.generateCitizenToken(eq(adultWithoutNin), any())).thenReturn("refreshed.adult.token");

        String refreshedToken = lifecycleService.upgradeAdultNin(adultCode, adultNin);
        assertNotNull(refreshedToken);
        assertEquals(adultNin, adultWithoutNin.getNin());

        // Post-upgrade: citizen is now NIN compliant
        when(userAuthPublicService.isAdultNinCompliant(adultCode)).thenReturn(true);
        when(userAuthPublicService.getCitizenDateOfBirth(adultCode)).thenReturn(Optional.of(adultDob));
        when(userAuthPublicService.getCitizenGender(adultCode)).thenReturn(Optional.of("MALE"));

        // =====================================================================
        // STAGE 4: Adult Economic Profile, Senior Care Home & Polygamous Family
        // =====================================================================
        // Senior Citizen updates retirement & requests Adult Care Home placement (Track E)
        when(economicProfileRepo.findByCitizenCode(adultCode)).thenReturn(Optional.empty());
        when(economicProfileRepo.save(any(AdultEconomicProfile.class))).thenAnswer(i -> {
            AdultEconomicProfile p = i.getArgument(0);
            p.setId(50L);
            p.setCreatedAt(OffsetDateTime.now());
            p.setUpdatedAt(OffsetDateTime.now());
            return p;
        });

        SaveAdultEconomicProfileRequest seniorReq = SaveAdultEconomicProfileRequest.builder()
                .isRetired(true)
                .pensionProviderName("Stanbic IBTC Pension")
                .interestedInAdultCareHome(true) // Crucial Social Welfare Placement Request
                .hasBusiness(false)
                .isEmployed(false)
                .isUnemployed(false)
                .hasHmo(true)
                .hmoProviderName("Reliance HMO")
                .hmoPolicyNumber("POL-554433")
                .build();

        AdultEconomicProfileDto seniorDto = economicService.saveOrUpdateProfile(adultCode, seniorReq);
        assertNotNull(seniorDto);
        assertTrue(seniorDto.getIsRetired());
        assertEquals("Stanbic IBTC Pension", seniorDto.getPensionProviderName());
        assertTrue(seniorDto.getInterestedInAdultCareHome(), "Care home preference must be recorded for admin welfare inspection");

        // Adult Male records Polygamous Family Demographics
        AdultFamilyService familyService = new AdultFamilyService(familyProfileRepo, null, userAuthPublicService);
        when(familyProfileRepo.findByCitizenCode(adultCode)).thenReturn(Optional.empty());
        when(familyProfileRepo.save(any(AdultFamilyProfile.class))).thenAnswer(i -> {
            AdultFamilyProfile p = i.getArgument(0);
            p.setId(60L);
            p.setCreatedAt(OffsetDateTime.now());
            p.setUpdatedAt(OffsetDateTime.now());
            return p;
        });

        SaveAdultFamilyProfileRequest familyReq = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("MARRIED")
                .numberOfWives(3) // Polygamous aggregated wives count
                .hasChildren(true)
                .numberOfChildren(5)
                .build();

        AdultFamilyProfileDto familyDto = familyService.saveOrUpdateProfile(adultCode, familyReq);
        assertNotNull(familyDto);
        assertEquals("MARRIED", familyDto.getMaritalStatus());
        assertEquals(3, familyDto.getNumberOfWives());
        assertTrue(familyDto.getHasChildren());
        assertEquals(5, familyDto.getNumberOfChildren());

        // =====================================================================
        // STAGE 5: Decoupled Maternal Antenatal Care (Female Citizen)
        // =====================================================================
        String motherCode = "CITI-MOTHER-400";
        when(userAuthPublicService.getCitizenDateOfBirth(motherCode)).thenReturn(Optional.of(LocalDate.now().minusYears(27)));
        when(userAuthPublicService.getCitizenGender(motherCode)).thenReturn(Optional.of("FEMALE"));

        MaternalHealthService maternalService = new MaternalHealthService(maternalRepo, userAuthPublicService);
        when(maternalRepo.findByCitizenCode(motherCode)).thenReturn(Optional.empty());
        when(maternalRepo.save(any(MaternalHealthProfile.class))).thenAnswer(i -> {
            MaternalHealthProfile p = i.getArgument(0);
            p.setId(70L);
            p.setCreatedAt(OffsetDateTime.now());
            p.setUpdatedAt(OffsetDateTime.now());
            return p;
        });

        SaveMaternalHealthRequest maternalReq = SaveMaternalHealthRequest.builder()
                .isPregnant(true)
                .hasStartedAntenatal(true)
                .antenatalHospitalName("LUTH Women & Children Hospital")
                .estimatedDueDate(LocalDate.now().plusMonths(4))
                .trimester(2)
                .highRiskPregnancyFlag(false)
                .ancVisitsCount(2)
                .notes("Healthy progression")
                .build();

        MaternalHealthProfileDto maternalDto = maternalService.saveOrUpdateProfile(motherCode, maternalReq);
        assertNotNull(maternalDto);
        assertTrue(maternalDto.getIsPregnant());
        assertTrue(maternalDto.getHasStartedAntenatal());
        assertEquals("LUTH Women & Children Hospital", maternalDto.getAntenatalHospitalName());
        assertEquals(2, maternalDto.getTrimester());
    }
}

