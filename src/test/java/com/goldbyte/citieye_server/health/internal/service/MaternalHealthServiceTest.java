package com.goldbyte.citieye_server.health.internal.service;

import com.goldbyte.citieye_server.health.internal.dto.MaternalHealthProfileDto;
import com.goldbyte.citieye_server.health.internal.dto.SaveMaternalHealthRequest;
import com.goldbyte.citieye_server.health.internal.model.MaternalHealthProfile;
import com.goldbyte.citieye_server.health.internal.repo.MaternalHealthProfileRepository;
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
class MaternalHealthServiceTest {

    @Mock
    private MaternalHealthProfileRepository maternalRepository;

    @Mock
    private UserAuthPublicService userAuthPublicService;

    @InjectMocks
    private MaternalHealthService maternalHealthService;

    private static final String FEMALE_CODE = "CTI-FEMALE-001";
    private static final String MALE_CODE = "CTI-MALE-001";

    @BeforeEach
    void setUp() {
        lenient().when(userAuthPublicService.getCitizenDateOfBirth(FEMALE_CODE))
                .thenReturn(Optional.of(LocalDate.now().minusYears(26)));
        lenient().when(userAuthPublicService.getCitizenGender(FEMALE_CODE))
                .thenReturn(Optional.of("FEMALE"));

        lenient().when(userAuthPublicService.getCitizenDateOfBirth(MALE_CODE))
                .thenReturn(Optional.of(LocalDate.now().minusYears(29)));
        lenient().when(userAuthPublicService.getCitizenGender(MALE_CODE))
                .thenReturn(Optional.of("MALE"));

        lenient().when(maternalRepository.save(any(MaternalHealthProfile.class)))
                .thenAnswer(invocation -> {
                    MaternalHealthProfile p = invocation.getArgument(0);
                    if (p.getId() == null) {
                        p.setId(200L);
                    }
                    if (p.getCreatedAt() == null) {
                        p.setCreatedAt(OffsetDateTime.now());
                    }
                    p.setUpdatedAt(OffsetDateTime.now());
                    return p;
                });
    }

    @Test
    @DisplayName("Female pregnant with antenatal started and hospital provided succeeds")
    void testSaveProfile_pregnantAntenatalStarted_success() {
        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(true)
                .hasStartedAntenatal(true)
                .antenatalHospitalName("Central Women & Children Hospital")
                .estimatedDueDate(LocalDate.now().plusMonths(5))
                .trimester(2)
                .highRiskPregnancyFlag(false)
                .ancVisitsCount(3)
                .notes("All vital signs normal")
                .build();

        when(maternalRepository.findByCitizenCode(FEMALE_CODE)).thenReturn(Optional.empty());

        MaternalHealthProfileDto dto = maternalHealthService.saveOrUpdateProfile(FEMALE_CODE, req);

        assertNotNull(dto);
        assertTrue(dto.getIsPregnant());
        assertTrue(dto.getHasStartedAntenatal());
        assertEquals("Central Women & Children Hospital", dto.getAntenatalHospitalName());
        assertEquals(2, dto.getTrimester());
        assertEquals(3, dto.getAncVisitsCount());
        verify(maternalRepository, times(1)).save(any(MaternalHealthProfile.class));
    }

    @Test
    @DisplayName("Female pregnant with antenatal started but missing hospital fails validation")
    void testSaveProfile_pregnantAntenatalStartedMissingHospital_throwsBadRequest() {
        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(true)
                .hasStartedAntenatal(true)
                .antenatalHospitalName("   ")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> maternalHealthService.saveOrUpdateProfile(FEMALE_CODE, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Antenatal hospital name is required"));
    }

    @Test
    @DisplayName("Female pregnant but hasStartedAntenatal missing fails validation")
    void testSaveProfile_pregnantMissingAntenatalStatus_throwsBadRequest() {
        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(true)
                .hasStartedAntenatal(null)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> maternalHealthService.saveOrUpdateProfile(FEMALE_CODE, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("hasStartedAntenatal must be specified"));
    }

    @Test
    @DisplayName("Female not pregnant clears and resets antenatal attributes")
    void testSaveProfile_notPregnant_resetsAntenatalFields() {
        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(false)
                .hasStartedAntenatal(true)
                .antenatalHospitalName("General Hospital")
                .build();

        when(maternalRepository.findByCitizenCode(FEMALE_CODE)).thenReturn(Optional.empty());

        MaternalHealthProfileDto dto = maternalHealthService.saveOrUpdateProfile(FEMALE_CODE, req);

        assertNotNull(dto);
        assertFalse(dto.getIsPregnant());
        assertFalse(dto.getHasStartedAntenatal());
        assertNull(dto.getAntenatalHospitalName());
        assertNull(dto.getEstimatedDueDate());
        assertNull(dto.getTrimester());
        assertFalse(dto.getHighRiskPregnancyFlag());
        assertEquals(0, dto.getAncVisitsCount());
    }

    @Test
    @DisplayName("Male citizen attempting to log maternal health is rejected with 400 Bad Request")
    void testSaveProfile_maleCitizen_throwsBadRequest() {
        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(false)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> maternalHealthService.saveOrUpdateProfile(MALE_CODE, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("only applicable to female citizens"));
    }

    @Test
    @DisplayName("Decoupled verification: single female can log pregnancy without marital checks")
    void testSaveProfile_decoupledFromMaritalStatus_success() {
        // Zero interactions or queries to marital profile repository
        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(true)
                .hasStartedAntenatal(false)
                .build();

        when(maternalRepository.findByCitizenCode(FEMALE_CODE)).thenReturn(Optional.empty());

        MaternalHealthProfileDto dto = maternalHealthService.saveOrUpdateProfile(FEMALE_CODE, req);

        assertNotNull(dto);
        assertTrue(dto.getIsPregnant());
        assertFalse(dto.getHasStartedAntenatal());
    }

    @Test
    @DisplayName("Minor female (<16) saving maternal profile fails validation")
    void testSaveProfile_minorFemale_throwsBadRequest() {
        String minorCode = "CTI-MINOR-FEMALE";
        when(userAuthPublicService.getCitizenDateOfBirth(minorCode))
                .thenReturn(Optional.of(LocalDate.now().minusYears(15)));

        SaveMaternalHealthRequest req = SaveMaternalHealthRequest.builder()
                .isPregnant(false)
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> maternalHealthService.saveOrUpdateProfile(minorCode, req));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("16 years or older"));
    }

    @Test
    @DisplayName("Retrieving maternal profile returns DTO")
    void testGetProfile_found_success() {
        MaternalHealthProfile profile = MaternalHealthProfile.builder()
                .id(1L)
                .citizenCode(FEMALE_CODE)
                .isPregnant(true)
                .hasStartedAntenatal(true)
                .antenatalHospitalName("St. Luke Clinic")
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();

        when(maternalRepository.findByCitizenCode(FEMALE_CODE)).thenReturn(Optional.of(profile));

        MaternalHealthProfileDto dto = maternalHealthService.getProfile(FEMALE_CODE);

        assertNotNull(dto);
        assertTrue(dto.getIsPregnant());
        assertEquals("St. Luke Clinic", dto.getAntenatalHospitalName());
    }

    @Test
    @DisplayName("Retrieving non-existent maternal profile throws 404 NOT_FOUND")
    void testGetProfile_notFound_throwsNotFound() {
        when(maternalRepository.findByCitizenCode("UNKNOWN")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> maternalHealthService.getProfile("UNKNOWN"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}

