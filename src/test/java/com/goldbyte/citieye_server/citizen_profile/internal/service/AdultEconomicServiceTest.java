package com.goldbyte.citieye_server.citizen_profile.internal.service;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.*;
import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultEconomicProfile;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.AdultEconomicProfileRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdultEconomicServiceTest {

    @Mock
    private AdultEconomicProfileRepository repository;

    @Mock
    private UserAuthPublicService userAuthPublicService;

    @InjectMocks
    private AdultEconomicService service;

    private AdultEconomicProfile testProfile;

    @BeforeEach
    void setUp() {
        lenient().when(userAuthPublicService.isAdultNinCompliant(anyString())).thenReturn(true);
        testProfile = new AdultEconomicProfile();
        testProfile.setId(1L);
        testProfile.setCitizenCode("CTI-ADULT-001");
        testProfile.setCreatedAt(OffsetDateTime.now());
        testProfile.setUpdatedAt(OffsetDateTime.now());
    }

    @Test
    @DisplayName("Save full adult economic profile: success")
    void testSaveProfile_success() {
        SaveAdultEconomicProfileRequest req = SaveAdultEconomicProfileRequest.builder()
                .isUndergoingVocationalTraining(true)
                .vocationalTradeKind("Solar Installation")
                .vocationalCenterName("Green Energy Academy")
                .vocationalCenterLocation("Benin City, Edo State")
                .vocationalDurationMonths(6)
                .hasBusiness(true)
                .businessName("Apex Tech Hub")
                .businessNature("Information Technology")
                .isCacRegistered(true)
                .cacRegistrationNumber("RC1234567")
                .isEmployed(true)
                .employerName("Goldbyte Solutions")
                .employerAddress("15 Tech Avenue, Lagos")
                .natureOfEmployment("FULL_TIME")
                .isRetired(false)
                .hasHmo(true)
                .hmoProviderName("Reliance HMO")
                .hmoPolicyNumber("POL-999")
                .build();

        when(repository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(repository.save(any(AdultEconomicProfile.class))).thenAnswer(i -> i.getArgument(0));

        AdultEconomicProfileDto dto = service.saveOrUpdateProfile("CTI-ADULT-001", req);

        assertNotNull(dto);
        assertTrue(dto.getIsUndergoingVocationalTraining());
        assertEquals("Solar Installation", dto.getVocationalTradeKind());
        assertTrue(dto.getHasBusiness());
        assertEquals("Apex Tech Hub", dto.getBusinessName());
        assertEquals("RC1234567", dto.getCacRegistrationNumber());
        assertTrue(dto.getIsEmployed());
        assertEquals("Goldbyte Solutions", dto.getEmployerName());
        assertTrue(dto.getHasHmo());
        assertEquals("Reliance HMO", dto.getHmoProviderName());
    }

    @Test
    @DisplayName("Validation: CAC registration number required when isCacRegistered is true")
    void testSaveProfile_cacNumberRequired() {
        SaveAdultEconomicProfileRequest req = SaveAdultEconomicProfileRequest.builder()
                .hasBusiness(true)
                .businessName("Apex Hub")
                .businessNature("Retail")
                .isCacRegistered(true)
                .cacRegistrationNumber(null)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.saveOrUpdateProfile("CTI-ADULT-001", req));
        assertTrue(ex.getReason().contains("CAC registration number is required"));
    }

    @Test
    @DisplayName("Validation: Employment requires employer name, address, and valid nature")
    void testSaveProfile_employmentValidation() {
        SaveAdultEconomicProfileRequest req = SaveAdultEconomicProfileRequest.builder()
                .isEmployed(true)
                .employerName(null)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.saveOrUpdateProfile("CTI-ADULT-001", req));
        assertTrue(ex.getReason().contains("Employer name is required"));
    }

    @Test
    @DisplayName("Validation: Unemployment requires desired next step")
    void testSaveProfile_unemploymentValidation() {
        SaveAdultEconomicProfileRequest req = SaveAdultEconomicProfileRequest.builder()
                .isUnemployed(true)
                .unemployedDesiredNextStep(null)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.saveOrUpdateProfile("CTI-ADULT-001", req));
        assertTrue(ex.getReason().contains("Valid desired next step is required"));
    }

    @Test
    @DisplayName("Validation: Retirement requires pension provider name (PFA)")
    void testSaveProfile_retirementValidation() {
        SaveAdultEconomicProfileRequest req = SaveAdultEconomicProfileRequest.builder()
                .isRetired(true)
                .pensionProviderName(null)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.saveOrUpdateProfile("CTI-ADULT-001", req));
        assertTrue(ex.getReason().contains("Pension provider name is required"));
    }

    @Test
    @DisplayName("Partial Patch: updateRetirementTrack with elder care home placement interest")
    void testUpdateRetirementTrack_withCareHome() {
        UpdateRetirementTrackRequest req = UpdateRetirementTrackRequest.builder()
                .isRetired(true)
                .pensionProviderName("Stanbic IBTC Pension")
                .interestedInAdultCareHome(true)
                .build();

        when(repository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(repository.save(any(AdultEconomicProfile.class))).thenAnswer(i -> i.getArgument(0));

        AdultEconomicProfileDto dto = service.updateRetirementTrack("CTI-ADULT-001", req);

        assertNotNull(dto);
        assertTrue(dto.getIsRetired());
        assertEquals("Stanbic IBTC Pension", dto.getPensionProviderName());
        assertTrue(dto.getInterestedInAdultCareHome());
    }

    @Test
    @DisplayName("Partial Patch: updateHmoTrack")
    void testUpdateHmoTrack() {
        UpdateHmoTrackRequest req = UpdateHmoTrackRequest.builder()
                .hasHmo(true)
                .hmoProviderName("Hygeia HMO")
                .hmoPolicyNumber("HYG-12345")
                .build();

        when(repository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(repository.save(any(AdultEconomicProfile.class))).thenAnswer(i -> i.getArgument(0));

        AdultEconomicProfileDto dto = service.updateHmoTrack("CTI-ADULT-001", req);

        assertNotNull(dto);
        assertTrue(dto.getHasHmo());
        assertEquals("Hygeia HMO", dto.getHmoProviderName());
        assertEquals("HYG-12345", dto.getHmoPolicyNumber());
    }

    @Test
    @DisplayName("Adult >= 18 without NIN is blocked from updating economic profile")
    void testSaveProfile_adultWithoutNin_throwsBadRequest() {
        when(userAuthPublicService.isAdultNinCompliant("CTI-ADULT-NONIN")).thenReturn(false);

        SaveAdultEconomicProfileRequest req = SaveAdultEconomicProfileRequest.builder()
                .hasBusiness(false)
                .isEmployed(false)
                .isUnemployed(false)
                .isRetired(false)
                .hasHmo(false)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.saveOrUpdateProfile("CTI-ADULT-NONIN", req));

        assertTrue(ex.getReason().contains("NIN required: Citizens aged 18 and older"));
    }
}

