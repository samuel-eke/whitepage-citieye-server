package com.goldbyte.citieye_server.education.internal.service;

import com.goldbyte.citieye_server.education.internal.dto.*;
import com.goldbyte.citieye_server.education.internal.model.AdultTertiaryProfile;
import com.goldbyte.citieye_server.education.internal.model.AdultTertiaryResult;
import com.goldbyte.citieye_server.education.internal.repo.AdultTertiaryProfileRepository;
import com.goldbyte.citieye_server.education.internal.repo.AdultTertiaryResultRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdultTertiaryServiceTest {

    @Mock
    private AdultTertiaryProfileRepository profileRepository;

    @Mock
    private AdultTertiaryResultRepository resultRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private UserAuthPublicService userAuthPublicService;

    @InjectMocks
    private AdultTertiaryService service;

    private AdultTertiaryProfile testProfile;

    @BeforeEach
    void setUp() {
        lenient().when(userAuthPublicService.isAdultNinCompliant(anyString())).thenReturn(true);
        testProfile = new AdultTertiaryProfile();
        testProfile.setId(1L);
        testProfile.setCitizenCode("CTI-ADULT-001");
        testProfile.setInstitutionName("University of Benin");
        testProfile.setInstitutionType("FEDERAL_UNIVERSITY");
        testProfile.setCourseOfStudy("Computer Science");
        testProfile.setDurationOfCourseYears(4);
        testProfile.setCurrentLevel("100_LEVEL");
        testProfile.setCurrentSemester("FIRST_SEMESTER");
        testProfile.setAcademicSession("2025/2026");
        testProfile.setCreatedAt(OffsetDateTime.now());
        testProfile.setUpdatedAt(OffsetDateTime.now());
    }

    @Test
    @DisplayName("Save or Update Profile: Baseline tertiary enrollment success")
    void testSaveProfile_success() {
        SaveAdultTertiaryProfileRequest req = SaveAdultTertiaryProfileRequest.builder()
                .institutionName("University of Benin")
                .institutionType("FEDERAL_UNIVERSITY")
                .courseOfStudy("Computer Science")
                .durationOfCourseYears(4)
                .currentLevel("100_LEVEL")
                .currentSemester("FIRST_SEMESTER")
                .academicSession("2025/2026")
                .build();

        when(profileRepository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(resultRepository.findAllByCitizenCodeOrderByAcademicSessionDescSemesterAsc("CTI-ADULT-001"))
                .thenReturn(Collections.emptyList());

        AdultTertiaryProfileDto dto = service.saveOrUpdateProfile("CTI-ADULT-001", req);

        assertNotNull(dto);
        assertEquals("University of Benin", dto.getInstitutionName());
        assertEquals("100_LEVEL", dto.getCurrentLevel());
        assertEquals("FIRST_SEMESTER", dto.getCurrentSemester());
        assertFalse(dto.getCanAdvanceSemester());
        assertFalse(dto.getCanAdvanceLevel());
    }

    @Test
    @DisplayName("Save Profile: Rejects invalid level")
    void testSaveProfile_invalidLevel() {
        SaveAdultTertiaryProfileRequest req = SaveAdultTertiaryProfileRequest.builder()
                .institutionName("University of Benin")
                .institutionType("FEDERAL_UNIVERSITY")
                .courseOfStudy("Computer Science")
                .durationOfCourseYears(4)
                .currentLevel("PRIMARY_6")
                .currentSemester("FIRST_SEMESTER")
                .academicSession("2025/2026")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.saveOrUpdateProfile("CTI-ADULT-001", req));
        assertTrue(ex.getReason().contains("Invalid tertiary level"));
    }

    @Test
    @DisplayName("Submit Semester Result: uploads file and stores result")
    void testSubmitSemesterResult_success() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "transcript_s1.pdf", "application/pdf", "dummy transcript content".getBytes());

        when(profileRepository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(fileStorageService.storeFile(file)).thenReturn("/uploads/result-cards/uuid_transcript.pdf");

        when(resultRepository.findByCitizenCodeAndAcademicSessionAndAcademicLevelAndSemester(
                "CTI-ADULT-001", "2025/2026", "100_LEVEL", "FIRST_SEMESTER")).thenReturn(Optional.empty());

        when(resultRepository.save(any(AdultTertiaryResult.class))).thenAnswer(i -> {
            AdultTertiaryResult r = i.getArgument(0);
            r.setId(5L);
            return r;
        });

        AdultTertiaryResultDto dto = service.submitSemesterResult(
                "CTI-ADULT-001", "2025/2026", "100_LEVEL", "FIRST_SEMESTER",
                new BigDecimal("4.25"), file, LocalDate.now(), "First semester cleared");

        assertNotNull(dto);
        assertEquals("100_LEVEL", dto.getAcademicLevel());
        assertEquals("FIRST_SEMESTER", dto.getSemester());
        assertEquals(new BigDecimal("4.25"), dto.getGpa());
        assertEquals("/uploads/result-cards/uuid_transcript.pdf", dto.getResultDocumentUrl());
    }

    @Test
    @DisplayName("Progression Gate: Advance semester blocked if First Semester result missing")
    void testAdvanceSemester_blockedWithoutFirstSemesterResult() {
        when(profileRepository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(resultRepository.findByCitizenCodeAndAcademicSessionAndAcademicLevelAndSemester(
                "CTI-ADULT-001", "2025/2026", "100_LEVEL", "FIRST_SEMESTER")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.advanceSemester("CTI-ADULT-001", "SECOND_SEMESTER"));
        assertTrue(ex.getReason().contains("Semester advancement blocked"));
    }

    @Test
    @DisplayName("Progression Gate: Advance semester succeeds when First Semester result exists")
    void testAdvanceSemester_successWithFirstSemesterResult() {
        AdultTertiaryResult sem1 = new AdultTertiaryResult();
        sem1.setSemester("FIRST_SEMESTER");
        sem1.setAcademicLevel("100_LEVEL");
        sem1.setAcademicSession("2025/2026");

        when(profileRepository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(resultRepository.findByCitizenCodeAndAcademicSessionAndAcademicLevelAndSemester(
                "CTI-ADULT-001", "2025/2026", "100_LEVEL", "FIRST_SEMESTER")).thenReturn(Optional.of(sem1));
        when(resultRepository.findAllByCitizenCodeOrderByAcademicSessionDescSemesterAsc("CTI-ADULT-001"))
                .thenReturn(List.of(sem1));

        AdultTertiaryProfileDto dto = service.advanceSemester("CTI-ADULT-001", "SECOND_SEMESTER");

        assertNotNull(dto);
        assertEquals("SECOND_SEMESTER", testProfile.getCurrentSemester());
        verify(profileRepository).save(testProfile);
    }

    @Test
    @DisplayName("Progression Gate: Advance level blocked if both semesters are not uploaded")
    void testAdvanceLevel_blockedIfIncompleteSemesters() {
        AdultTertiaryResult sem1 = new AdultTertiaryResult();
        sem1.setSemester("FIRST_SEMESTER");

        when(profileRepository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(resultRepository.findAllByCitizenCodeAndAcademicSessionAndAcademicLevelOrderBySemesterAsc(
                "CTI-ADULT-001", "2025/2026", "100_LEVEL")).thenReturn(List.of(sem1));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.advanceLevel("CTI-ADULT-001", "200_LEVEL", "2026/2027"));
        assertTrue(ex.getReason().contains("Level advancement blocked"));
    }

    @Test
    @DisplayName("Progression Gate: Advance level succeeds when both semesters uploaded")
    void testAdvanceLevel_success() {
        AdultTertiaryResult sem1 = new AdultTertiaryResult();
        sem1.setSemester("FIRST_SEMESTER");
        sem1.setAcademicLevel("100_LEVEL");
        sem1.setAcademicSession("2025/2026");

        AdultTertiaryResult sem2 = new AdultTertiaryResult();
        sem2.setSemester("SECOND_SEMESTER");
        sem2.setAcademicLevel("100_LEVEL");
        sem2.setAcademicSession("2025/2026");

        when(profileRepository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(resultRepository.findAllByCitizenCodeAndAcademicSessionAndAcademicLevelOrderBySemesterAsc(
                "CTI-ADULT-001", "2025/2026", "100_LEVEL")).thenReturn(List.of(sem1, sem2));
        when(resultRepository.findAllByCitizenCodeOrderByAcademicSessionDescSemesterAsc("CTI-ADULT-001"))
                .thenReturn(List.of(sem1, sem2));

        AdultTertiaryProfileDto dto = service.advanceLevel("CTI-ADULT-001", "200_LEVEL", "2026/2027");

        assertNotNull(dto);
        assertEquals("200_LEVEL", testProfile.getCurrentLevel());
        assertEquals("FIRST_SEMESTER", testProfile.getCurrentSemester());
        assertEquals("2026/2027", testProfile.getAcademicSession());
        verify(profileRepository).save(testProfile);
    }

    @Test
    @DisplayName("Progression Gate: Rejects invalid ladder skip (e.g. 100_LEVEL directly to 300_LEVEL)")
    void testAdvanceLevel_rejectsSkip() {
        AdultTertiaryResult sem1 = new AdultTertiaryResult();
        sem1.setSemester("FIRST_SEMESTER");

        AdultTertiaryResult sem2 = new AdultTertiaryResult();
        sem2.setSemester("SECOND_SEMESTER");

        when(profileRepository.findByCitizenCode("CTI-ADULT-001")).thenReturn(Optional.of(testProfile));
        when(resultRepository.findAllByCitizenCodeAndAcademicSessionAndAcademicLevelOrderBySemesterAsc(
                "CTI-ADULT-001", "2025/2026", "100_LEVEL")).thenReturn(List.of(sem1, sem2));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.advanceLevel("CTI-ADULT-001", "300_LEVEL", "2026/2027"));
        assertTrue(ex.getReason().contains("Invalid level advancement step"));
    }

    @Test
    @DisplayName("Adult >= 18 without NIN is blocked from updating tertiary profile")
    void testSaveProfile_adultWithoutNin_throwsBadRequest() {
        when(userAuthPublicService.isAdultNinCompliant("CTI-ADULT-NONIN")).thenReturn(false);

        SaveAdultTertiaryProfileRequest req = SaveAdultTertiaryProfileRequest.builder()
                .institutionName("University of Lagos")
                .institutionType("FEDERAL_UNIVERSITY")
                .courseOfStudy("Law")
                .durationOfCourseYears(5)
                .currentLevel("100_LEVEL")
                .academicSession("2025/2026")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.saveOrUpdateProfile("CTI-ADULT-NONIN", req));

        assertTrue(ex.getReason().contains("NIN required: Citizens aged 18 and older"));
    }
}

