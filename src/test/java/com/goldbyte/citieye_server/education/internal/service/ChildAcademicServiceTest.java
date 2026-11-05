package com.goldbyte.citieye_server.education.internal.service;

import com.goldbyte.citieye_server.education.internal.dto.*;
import com.goldbyte.citieye_server.education.internal.model.ChildAcademicProfile;
import com.goldbyte.citieye_server.education.internal.model.ChildTermResult;
import com.goldbyte.citieye_server.education.internal.repo.ChildAcademicProfileRepository;
import com.goldbyte.citieye_server.education.internal.repo.ChildTermResultRepository;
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
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChildAcademicServiceTest {

    @Mock
    private ChildAcademicProfileRepository profileRepository;

    @Mock
    private ChildTermResultRepository termResultRepository;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private ChildAcademicService childAcademicService;

    private ChildAcademicProfile testProfile;

    @BeforeEach
    void setUp() {
        testProfile = new ChildAcademicProfile();
        testProfile.setId(1L);
        testProfile.setCitizenCode("CTI-CH-001");
        testProfile.setSchoolName("Kings College");
        testProfile.setCurrentClass("PRIMARY_4");
        testProfile.setCurrentTerm(1);
        testProfile.setAcademicSession("2025/2026");
        testProfile.setEnrollmentDate(LocalDate.of(2025, 9, 10));
    }

    @Test
    @DisplayName("Baseline Enrollment: Child registers at Primary 4 without needing previous class results")
    void testBaselineEnrollment_success() {
        SaveChildAcademicProfileRequest req = SaveChildAcademicProfileRequest.builder()
                .schoolName("Kings College")
                .currentClass("PRIMARY_4")
                .currentTerm(1)
                .academicSession("2025/2026")
                .enrollmentDate(LocalDate.of(2025, 9, 10))
                .build();

        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.empty());
        when(profileRepository.save(any(ChildAcademicProfile.class))).thenAnswer(i -> {
            ChildAcademicProfile p = i.getArgument(0);
            p.setId(1L);
            return p;
        });
        when(termResultRepository.findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc("CTI-CH-001"))
                .thenReturn(Collections.emptyList());

        // When saving, it returns getProfile
        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));

        ChildAcademicProfileDto dto = childAcademicService.saveOrUpdateProfile("CTI-CH-001", req);

        assertNotNull(dto);
        assertEquals("PRIMARY_4", dto.getCurrentClass());
        assertEquals(1, dto.getCurrentTerm());
        assertEquals("Kings College", dto.getSchoolName());
        assertFalse(dto.getIsPromotionEligible());
        assertTrue(dto.getCompletedTermsForSession().isEmpty());
    }

    @Test
    @DisplayName("Baseline Enrollment: Rejects invalid ladder class grade")
    void testBaselineEnrollment_invalidGrade() {
        SaveChildAcademicProfileRequest req = SaveChildAcademicProfileRequest.builder()
                .schoolName("Kings College")
                .currentClass("UNIVERSITY_YEAR_1")
                .currentTerm(1)
                .academicSession("2025/2026")
                .enrollmentDate(LocalDate.now())
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> childAcademicService.saveOrUpdateProfile("CTI-CH-001", req));
        assertTrue(ex.getReason().contains("Invalid class grade"));
    }

    @Test
    @DisplayName("Submit Term Result: uploads file and stores score")
    void testSubmitTermResult_success() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report_card.pdf", "application/pdf", "dummy pdf content".getBytes());

        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(fileStorageService.storeFile(file)).thenReturn("/uploads/result-cards/test_uuid.pdf");
        when(termResultRepository.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
                "CTI-CH-001", "2025/2026", "PRIMARY_4", 1)).thenReturn(Optional.empty());

        when(termResultRepository.save(any(ChildTermResult.class))).thenAnswer(i -> {
            ChildTermResult r = i.getArgument(0);
            r.setId(10L);
            return r;
        });

        ChildTermResultDto result = childAcademicService.submitTermResult(
                "CTI-CH-001", 1, new BigDecimal("82.50"), file, LocalDate.now(), "Good performance");

        assertNotNull(result);
        assertEquals(1, result.getTermNumber());
        assertEquals(new BigDecimal("82.50"), result.getAggregateScore());
        assertEquals("/uploads/result-cards/test_uuid.pdf", result.getResultDocumentUrl());
    }

    @Test
    @DisplayName("Gate 1: Advance to Term 2 is blocked if Term 1 result is missing")
    void testGate1_advanceToTerm2_blockedWithoutTerm1() {
        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(termResultRepository.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
                "CTI-CH-001", "2025/2026", "PRIMARY_4", 1)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> childAcademicService.advanceTerm("CTI-CH-001", 2));
        assertTrue(ex.getReason().contains("Term advancement blocked: You must upload Term 1 result"));
    }

    @Test
    @DisplayName("Gate 1: Advance to Term 2 succeeds when Term 1 result is uploaded")
    void testGate1_advanceToTerm2_successWithTerm1() {
        ChildTermResult term1 = new ChildTermResult();
        term1.setTermNumber(1);
        term1.setAcademicSession("2025/2026");
        term1.setClassGrade("PRIMARY_4");

        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(termResultRepository.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
                "CTI-CH-001", "2025/2026", "PRIMARY_4", 1)).thenReturn(Optional.of(term1));
        when(termResultRepository.findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc("CTI-CH-001"))
                .thenReturn(List.of(term1));

        ChildAcademicProfileDto dto = childAcademicService.advanceTerm("CTI-CH-001", 2);

        assertNotNull(dto);
        assertEquals(2, testProfile.getCurrentTerm());
        verify(profileRepository).save(testProfile);
    }

    @Test
    @DisplayName("Gate 1: Advance to Term 3 is blocked if Term 2 result is missing")
    void testGate1_advanceToTerm3_blockedWithoutTerm2() {
        testProfile.setCurrentTerm(2);
        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(termResultRepository.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
                "CTI-CH-001", "2025/2026", "PRIMARY_4", 2)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> childAcademicService.advanceTerm("CTI-CH-001", 3));
        assertTrue(ex.getReason().contains("Term advancement blocked: You must upload Term 2 result"));
    }

    @Test
    @DisplayName("Gate 2: Class promotion is blocked if any term (1, 2, or 3) is missing")
    void testGate2_promoteClass_blockedIfTermsIncomplete() {
        ChildTermResult term1 = new ChildTermResult();
        term1.setTermNumber(1);
        ChildTermResult term2 = new ChildTermResult();
        term2.setTermNumber(2);

        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(termResultRepository.findAllByCitizenCodeAndAcademicSessionAndClassGradeOrderByTermNumberAsc(
                "CTI-CH-001", "2025/2026", "PRIMARY_4")).thenReturn(List.of(term1, term2));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> childAcademicService.promoteClass("CTI-CH-001", "PRIMARY_5", "2026/2027"));
        assertTrue(ex.getReason().contains("Promotion blocked: Missing results for required terms"));
    }

    @Test
    @DisplayName("Gate 2: Class promotion succeeds when Terms 1, 2, and 3 are present")
    void testGate2_promoteClass_success() {
        ChildTermResult term1 = new ChildTermResult();
        term1.setTermNumber(1);
        term1.setAcademicSession("2025/2026");
        term1.setClassGrade("PRIMARY_4");

        ChildTermResult term2 = new ChildTermResult();
        term2.setTermNumber(2);
        term2.setAcademicSession("2025/2026");
        term2.setClassGrade("PRIMARY_4");

        ChildTermResult term3 = new ChildTermResult();
        term3.setTermNumber(3);
        term3.setAcademicSession("2025/2026");
        term3.setClassGrade("PRIMARY_4");

        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(termResultRepository.findAllByCitizenCodeAndAcademicSessionAndClassGradeOrderByTermNumberAsc(
                "CTI-CH-001", "2025/2026", "PRIMARY_4")).thenReturn(List.of(term1, term2, term3));
        when(termResultRepository.findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc("CTI-CH-001"))
                .thenReturn(List.of(term1, term2, term3));

        ChildAcademicProfileDto dto = childAcademicService.promoteClass("CTI-CH-001", "PRIMARY_5", "2026/2027");

        assertNotNull(dto);
        assertEquals("PRIMARY_5", testProfile.getCurrentClass());
        assertEquals(1, testProfile.getCurrentTerm());
        assertEquals("2026/2027", testProfile.getAcademicSession());
        verify(profileRepository).save(testProfile);
    }

    @Test
    @DisplayName("Ladder Validation: Direct skip from Primary 4 to JSS 1 is rejected")
    void testGate2_promoteClass_rejectsSkip() {
        ChildTermResult term1 = new ChildTermResult();
        term1.setTermNumber(1);
        term1.setAcademicSession("2026/2027");
        term1.setClassGrade("JSS_1");

        ChildTermResult term2 = new ChildTermResult();
        term2.setTermNumber(2);
        term2.setAcademicSession("2026/2027");
        term2.setClassGrade("JSS_1");

        ChildTermResult term3 = new ChildTermResult();
        term3.setTermNumber(3);
        term3.setAcademicSession("2026/2027");
        term3.setClassGrade("JSS_1");

        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(termResultRepository.findAllByCitizenCodeAndAcademicSessionAndClassGradeOrderByTermNumberAsc(
                "CTI-CH-001", "2025/2026", "PRIMARY_4")).thenReturn(List.of(term1, term2, term3));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> childAcademicService.promoteClass("CTI-CH-001", "JSS_1", "2026/2027"));
        assertTrue(ex.getReason().contains("Invalid promotion ladder step"));
    }

    @Test
    @DisplayName("Ladder Validation: Nigerian exception Primary 5 directly to JSS 1 is permitted")
    void testGate2_promoteClass_nigerianPrimary5ToJss1Permitted() {
        testProfile.setCurrentClass("PRIMARY_5");

        ChildTermResult term1 = new ChildTermResult();
        term1.setTermNumber(1);
        term1.setAcademicSession("2026/2027");
        term1.setClassGrade("JSS_1");

        ChildTermResult term2 = new ChildTermResult();
        term2.setTermNumber(2);
        term2.setAcademicSession("2026/2027");
        term2.setClassGrade("JSS_1");

        ChildTermResult term3 = new ChildTermResult();
        term3.setTermNumber(3);
        term3.setAcademicSession("2026/2027");
        term3.setClassGrade("JSS_1");

        when(profileRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(testProfile));
        when(termResultRepository.findAllByCitizenCodeAndAcademicSessionAndClassGradeOrderByTermNumberAsc(
                "CTI-CH-001", "2025/2026", "PRIMARY_5")).thenReturn(List.of(term1, term2, term3));
        when(termResultRepository.findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc("CTI-CH-001"))
                .thenReturn(List.of(term1, term2, term3));

        ChildAcademicProfileDto dto = childAcademicService.promoteClass("CTI-CH-001", "JSS_1", "2026/2027");

        assertNotNull(dto);
        assertEquals("JSS_1", testProfile.getCurrentClass());
        verify(profileRepository).save(testProfile);
    }
}
