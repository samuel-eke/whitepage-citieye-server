package com.goldbyte.citieye_server.citizen_profile.internal.service;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.AdultFamilyProfileDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.SaveAdultFamilyProfileRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultFamilyProfile;
import com.goldbyte.citieye_server.citizen_profile.internal.model.Profile;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.AdultFamilyProfileRepository;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.ProfileRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdultFamilyServiceTest {

    @Mock
    private AdultFamilyProfileRepository familyProfileRepository;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private UserAuthPublicService userAuthPublicService;

    @InjectMocks
    private AdultFamilyService adultFamilyService;

    private static final String MALE_CODE = "CTI-MALE-001";
    private static final String FEMALE_CODE = "CTI-FEMALE-001";

    @BeforeEach
    void setUp() {
        lenient().when(userAuthPublicService.isAdultNinCompliant(anyString())).thenReturn(true);

        lenient().when(userAuthPublicService.getCitizenDateOfBirth(MALE_CODE))
                .thenReturn(Optional.of(LocalDate.now().minusYears(30)));
        lenient().when(userAuthPublicService.getCitizenGender(MALE_CODE))
                .thenReturn(Optional.of("MALE"));

        lenient().when(userAuthPublicService.getCitizenDateOfBirth(FEMALE_CODE))
                .thenReturn(Optional.of(LocalDate.now().minusYears(28)));
        lenient().when(userAuthPublicService.getCitizenGender(FEMALE_CODE))
                .thenReturn(Optional.of("FEMALE"));

        lenient().when(familyProfileRepository.save(any(AdultFamilyProfile.class)))
                .thenAnswer(invocation -> {
                    AdultFamilyProfile p = invocation.getArgument(0);
                    if (p.getId() == null) {
                        p.setId(100L);
                    }
                    if (p.getCreatedAt() == null) {
                        p.setCreatedAt(OffsetDateTime.now());
                    }
                    p.setUpdatedAt(OffsetDateTime.now());
                    return p;
                });
    }

    @Test
    @DisplayName("Married male with polygamous household and children succeeds")
    void testSaveProfile_marriedMalePolygamous_success() {
        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("MARRIED")
                .numberOfWives(3)
                .hasChildren(true)
                .numberOfChildren(5)
                .build();

        when(familyProfileRepository.findByCitizenCode(MALE_CODE)).thenReturn(Optional.empty());
        when(profileRepository.findById(MALE_CODE)).thenReturn(Optional.of(new Profile()));

        AdultFamilyProfileDto dto = adultFamilyService.saveOrUpdateProfile(MALE_CODE, req);

        assertNotNull(dto);
        assertEquals(MALE_CODE, dto.getCitizenCode());
        assertEquals("MALE", dto.getGender());
        assertEquals("MARRIED", dto.getMaritalStatus());
        assertEquals(3, dto.getNumberOfWives());
        assertTrue(dto.getHasChildren());
        assertEquals(5, dto.getNumberOfChildren());
        verify(familyProfileRepository, times(1)).save(any(AdultFamilyProfile.class));
        verify(profileRepository, times(1)).save(any(Profile.class));
    }

    @Test
    @DisplayName("Married male with missing or < 1 wives fails validation")
    void testSaveProfile_marriedMaleMissingWives_throwsBadRequest() {
        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("MARRIED")
                .numberOfWives(null)
                .hasChildren(false)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> adultFamilyService.saveOrUpdateProfile(MALE_CODE, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("minimum 1"));
    }

    @Test
    @DisplayName("Single male attempting to supply numberOfWives > 0 fails validation")
    void testSaveProfile_singleMaleWithWives_throwsBadRequest() {
        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("SINGLE")
                .numberOfWives(2)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> adultFamilyService.saveOrUpdateProfile(MALE_CODE, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("only applicable to married male"));
    }

    @Test
    @DisplayName("Single male with children/dependents succeeds")
    void testSaveProfile_singleMaleWithChildren_success() {
        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("SINGLE")
                .hasChildren(true)
                .numberOfChildren(2)
                .build();

        when(familyProfileRepository.findByCitizenCode(MALE_CODE)).thenReturn(Optional.empty());

        AdultFamilyProfileDto dto = adultFamilyService.saveOrUpdateProfile(MALE_CODE, req);

        assertNotNull(dto);
        assertEquals("SINGLE", dto.getMaritalStatus());
        assertNull(dto.getNumberOfWives());
        assertTrue(dto.getHasChildren());
        assertEquals(2, dto.getNumberOfChildren());
    }

    @Test
    @DisplayName("Female citizen recording marital status and children succeeds")
    void testSaveProfile_femaleCitizen_success() {
        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("MARRIED")
                .hasChildren(true)
                .numberOfChildren(3)
                .build();

        when(familyProfileRepository.findByCitizenCode(FEMALE_CODE)).thenReturn(Optional.empty());

        AdultFamilyProfileDto dto = adultFamilyService.saveOrUpdateProfile(FEMALE_CODE, req);

        assertNotNull(dto);
        assertEquals("FEMALE", dto.getGender());
        assertEquals("MARRIED", dto.getMaritalStatus());
        assertNull(dto.getNumberOfWives());
        assertTrue(dto.getHasChildren());
        assertEquals(3, dto.getNumberOfChildren());
    }

    @Test
    @DisplayName("Female citizen specifying numberOfWives fails validation")
    void testSaveProfile_femaleWithWives_throwsBadRequest() {
        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("MARRIED")
                .numberOfWives(1)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> adultFamilyService.saveOrUpdateProfile(FEMALE_CODE, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("not applicable for female"));
    }

    @Test
    @DisplayName("Minor citizen (<16) saving family profile fails validation")
    void testSaveProfile_minorCitizen_throwsBadRequest() {
        String minorCode = "CTI-MINOR-001";
        when(userAuthPublicService.getCitizenDateOfBirth(minorCode))
                .thenReturn(Optional.of(LocalDate.now().minusYears(14)));

        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("SINGLE")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> adultFamilyService.saveOrUpdateProfile(minorCode, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("16 years or older"));
    }

    @Test
    @DisplayName("Invalid marital status fails validation")
    void testSaveProfile_invalidMaritalStatus_throwsBadRequest() {
        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("COHABITING")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> adultFamilyService.saveOrUpdateProfile(MALE_CODE, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Invalid marital status"));
    }

    @Test
    @DisplayName("Retrieving existing profile returns DTO")
    void testGetProfile_found_success() {
        AdultFamilyProfile profile = AdultFamilyProfile.builder()
                .id(1L)
                .citizenCode(MALE_CODE)
                .gender("MALE")
                .maritalStatus("MARRIED")
                .numberOfWives(2)
                .hasChildren(true)
                .numberOfChildren(4)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();

        when(familyProfileRepository.findByCitizenCode(MALE_CODE)).thenReturn(Optional.of(profile));

        AdultFamilyProfileDto dto = adultFamilyService.getProfile(MALE_CODE);

        assertNotNull(dto);
        assertEquals(2, dto.getNumberOfWives());
        assertEquals("MARRIED", dto.getMaritalStatus());
    }

    @Test
    @DisplayName("Retrieving non-existent profile throws 404 NOT_FOUND")
    void testGetProfile_notFound_throwsNotFound() {
        when(familyProfileRepository.findByCitizenCode("NON-EXISTENT")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> adultFamilyService.getProfile("NON-EXISTENT"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    @DisplayName("Adult >= 18 without NIN is blocked from updating family profile")
    void testSaveProfile_adultWithoutNin_throwsBadRequest() {
        when(userAuthPublicService.isAdultNinCompliant(MALE_CODE)).thenReturn(false);

        SaveAdultFamilyProfileRequest req = SaveAdultFamilyProfileRequest.builder()
                .maritalStatus("SINGLE")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> adultFamilyService.saveOrUpdateProfile(MALE_CODE, req));

        assertTrue(ex.getReason().contains("NIN required: Citizens aged 18 and older"));
    }
}

