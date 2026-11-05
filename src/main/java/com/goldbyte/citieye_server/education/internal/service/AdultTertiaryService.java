package com.goldbyte.citieye_server.education.internal.service;

import com.goldbyte.citieye_server.education.internal.dto.*;
import com.goldbyte.citieye_server.education.internal.model.AdultTertiaryProfile;
import com.goldbyte.citieye_server.education.internal.model.AdultTertiaryResult;
import com.goldbyte.citieye_server.education.internal.repo.AdultTertiaryProfileRepository;
import com.goldbyte.citieye_server.education.internal.repo.AdultTertiaryResultRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service managing adult tertiary education profiles, statements of results / transcript uploads,
 * sequential semester advancement gating, and multi-year level progression gating.
 */
@Service
public class AdultTertiaryService {

    private static final Logger log = LoggerFactory.getLogger(AdultTertiaryService.class);

    public static final List<String> UNIVERSITY_LADDER = List.of(
            "100_LEVEL", "200_LEVEL", "300_LEVEL", "400_LEVEL", "500_LEVEL", "600_LEVEL"
    );

    public static final List<String> POLYTECHNIC_LADDER = List.of(
            "ND_1", "ND_2", "HND_1", "HND_2"
    );

    public static final List<String> POSTGRADUATE_LADDER = List.of(
            "PGD", "MASTERS", "PHD"
    );

    public static final Set<String> ALLOWED_INSTITUTION_TYPES = Set.of(
            "FEDERAL_UNIVERSITY", "STATE_UNIVERSITY", "PRIVATE_UNIVERSITY",
            "POLYTECHNIC", "COLLEGE_OF_EDUCATION", "MONOTECHNIC",
            "INNOVATION_ENTERPRISE_INSTITUTION", "FEDERAL", "STATE", "PRIVATE"
    );

    private final AdultTertiaryProfileRepository profileRepository;
    private final AdultTertiaryResultRepository resultRepository;
    private final FileStorageService fileStorageService;
    private final UserAuthPublicService userAuthPublicService;

    public AdultTertiaryService(
            AdultTertiaryProfileRepository profileRepository,
            AdultTertiaryResultRepository resultRepository,
            FileStorageService fileStorageService,
            UserAuthPublicService userAuthPublicService) {
        this.profileRepository = profileRepository;
        this.resultRepository = resultRepository;
        this.fileStorageService = fileStorageService;
        this.userAuthPublicService = userAuthPublicService;
    }

    /**
     * Initializes or updates an adult student's tertiary academic profile.
     */
    @Transactional
    public AdultTertiaryProfileDto saveOrUpdateProfile(String citizenCode, SaveAdultTertiaryProfileRequest req) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (req == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile request is required.");
        }

        String cleanCode = citizenCode.trim();
        validateAdultNinCompliance(cleanCode);

        String normalizedLevel = req.getCurrentLevel().trim().toUpperCase();
        validateLevelGrade(normalizedLevel);

        String normalizedInstType = req.getInstitutionType().trim().toUpperCase();
        if (!ALLOWED_INSTITUTION_TYPES.contains(normalizedInstType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid institution type: " + normalizedInstType + ". Allowed: " + ALLOWED_INSTITUTION_TYPES);
        }

        AdultTertiaryProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseGet(() -> {
                    AdultTertiaryProfile p = new AdultTertiaryProfile();
                    p.setCitizenCode(citizenCode.trim());
                    p.setCreatedAt(OffsetDateTime.now());
                    return p;
                });

        profile.setInstitutionName(req.getInstitutionName().trim());
        profile.setInstitutionType(normalizedInstType);
        profile.setCourseOfStudy(req.getCourseOfStudy().trim());
        profile.setDurationOfCourseYears(req.getDurationOfCourseYears());
        profile.setCurrentLevel(normalizedLevel);
        profile.setCurrentSemester(req.getCurrentSemester() != null ? req.getCurrentSemester().trim().toUpperCase() : "FIRST_SEMESTER");
        profile.setAcademicSession(req.getAcademicSession().trim());
        profile.setUpdatedAt(OffsetDateTime.now());

        profileRepository.save(profile);
        return getProfile(citizenCode);
    }

    /**
     * Retrieves an adult student's tertiary profile and statement of results history.
     */
    @Transactional(readOnly = true)
    public AdultTertiaryProfileDto getProfile(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        AdultTertiaryProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Tertiary academic profile not found for citizen: " + citizenCode));

        List<AdultTertiaryResult> results = resultRepository
                .findAllByCitizenCodeOrderByAcademicSessionDescSemesterAsc(profile.getCitizenCode());

        // Check if student has uploaded First Semester result for current level/session
        boolean hasFirstSemester = results.stream().anyMatch(r ->
                r.getAcademicSession() != null && r.getAcademicSession().equalsIgnoreCase(profile.getAcademicSession()) &&
                r.getAcademicLevel() != null && r.getAcademicLevel().equalsIgnoreCase(profile.getCurrentLevel()) &&
                r.getSemester() != null && r.getSemester().equalsIgnoreCase("FIRST_SEMESTER"));

        // Check if student has uploaded Second Semester result for current level/session
        boolean hasSecondSemester = results.stream().anyMatch(r ->
                r.getAcademicSession() != null && r.getAcademicSession().equalsIgnoreCase(profile.getAcademicSession()) &&
                r.getAcademicLevel() != null && r.getAcademicLevel().equalsIgnoreCase(profile.getCurrentLevel()) &&
                r.getSemester() != null && r.getSemester().equalsIgnoreCase("SECOND_SEMESTER"));

        boolean canAdvanceSemester = "FIRST_SEMESTER".equalsIgnoreCase(profile.getCurrentSemester()) && hasFirstSemester;
        boolean canAdvanceLevel = hasFirstSemester && hasSecondSemester;

        List<AdultTertiaryResultDto> resultDtos = results.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());

        return AdultTertiaryProfileDto.builder()
                .id(profile.getId())
                .citizenCode(profile.getCitizenCode())
                .institutionName(profile.getInstitutionName())
                .institutionType(profile.getInstitutionType())
                .courseOfStudy(profile.getCourseOfStudy())
                .durationOfCourseYears(profile.getDurationOfCourseYears())
                .currentLevel(profile.getCurrentLevel())
                .currentSemester(profile.getCurrentSemester())
                .academicSession(profile.getAcademicSession())
                .canAdvanceSemester(canAdvanceSemester)
                .canAdvanceLevel(canAdvanceLevel)
                .results(resultDtos)
                .createdAt(profile.getCreatedAt())
                .updatedAt(profile.getUpdatedAt())
                .build();
    }

    /**
     * Submits a self-reported statement of results or academic transcript document.
     */
    @Transactional
    public AdultTertiaryResultDto submitSemesterResult(
            String citizenCode,
            String academicSession,
            String academicLevel,
            String semester,
            BigDecimal gpa,
            MultipartFile resultFile,
            LocalDate dateOfIssuance,
            String notes) {

        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        validateAdultNinCompliance(citizenCode.trim());
        if (resultFile == null || resultFile.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statement of results document (PDF or image) is required.");
        }

        AdultTertiaryProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Citizen must have an active tertiary profile before submitting results."));

        String sessionToUse = (academicSession != null && !academicSession.isBlank()) ? academicSession.trim() : profile.getAcademicSession();
        String levelToUse = (academicLevel != null && !academicLevel.isBlank()) ? academicLevel.trim().toUpperCase() : profile.getCurrentLevel();
        String semesterToUse = (semester != null && !semester.isBlank()) ? semester.trim().toUpperCase() : profile.getCurrentSemester();

        validateLevelGrade(levelToUse);
        validateSemester(semesterToUse);

        String storedFileUrl = fileStorageService.storeFile(resultFile);

        AdultTertiaryResult result = resultRepository.findByCitizenCodeAndAcademicSessionAndAcademicLevelAndSemester(
                profile.getCitizenCode(), sessionToUse, levelToUse, semesterToUse)
                .orElseGet(() -> {
                    AdultTertiaryResult r = new AdultTertiaryResult();
                    r.setCitizenCode(profile.getCitizenCode());
                    r.setAcademicSession(sessionToUse);
                    r.setAcademicLevel(levelToUse);
                    r.setSemester(semesterToUse);
                    r.setCreatedAt(OffsetDateTime.now());
                    return r;
                });

        result.setGpa(gpa);
        result.setResultDocumentUrl(storedFileUrl);
        result.setDateOfIssuance(dateOfIssuance != null ? dateOfIssuance : LocalDate.now());
        result.setNotes(notes);

        AdultTertiaryResult saved = resultRepository.save(result);
        log.info("Saved tertiary result for citizen '{}', session '{}', level '{}', semester '{}'",
                citizenCode, sessionToUse, levelToUse, semesterToUse);

        return mapToDto(saved);
    }

    /**
     * Progression Gate: Advance from FIRST_SEMESTER to SECOND_SEMESTER.
     * Strictly requires FIRST_SEMESTER result for the current level and session.
     */
    @Transactional
    public AdultTertiaryProfileDto advanceSemester(String citizenCode, String targetSemester) {
        if (citizenCode != null && !citizenCode.isBlank()) {
            validateAdultNinCompliance(citizenCode.trim());
        }
        if (targetSemester == null || targetSemester.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target semester is required.");
        }

        String normalizedTarget = targetSemester.trim().toUpperCase();
        validateSemester(normalizedTarget);

        AdultTertiaryProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tertiary profile not found."));

        if (normalizedTarget.equalsIgnoreCase(profile.getCurrentSemester())) {
            return getProfile(citizenCode);
        }

        if ("SECOND_SEMESTER".equalsIgnoreCase(normalizedTarget)) {
            boolean hasFirstSemester = resultRepository.findByCitizenCodeAndAcademicSessionAndAcademicLevelAndSemester(
                    profile.getCitizenCode(), profile.getAcademicSession(), profile.getCurrentLevel(), "FIRST_SEMESTER").isPresent();

            if (!hasFirstSemester) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Semester advancement blocked: You must upload First Semester result/transcript before advancing to Second Semester.");
            }
        }

        profile.setCurrentSemester(normalizedTarget);
        profile.setUpdatedAt(OffsetDateTime.now());
        profileRepository.save(profile);

        return getProfile(citizenCode);
    }

    /**
     * Progression Gate: Advance to next academic level (e.g., 100_LEVEL -> 200_LEVEL, ND_1 -> ND_2).
     * Strictly requires results for BOTH First Semester and Second Semester for the current level.
     */
    @Transactional
    public AdultTertiaryProfileDto advanceLevel(String citizenCode, String targetLevel, String nextAcademicSession) {
        if (citizenCode != null && !citizenCode.isBlank()) {
            validateAdultNinCompliance(citizenCode.trim());
        }
        if (targetLevel == null || targetLevel.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target level is required.");
        }
        if (nextAcademicSession == null || nextAcademicSession.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Next academic session is required.");
        }

        String normalizedTargetLevel = targetLevel.trim().toUpperCase();
        validateLevelGrade(normalizedTargetLevel);

        AdultTertiaryProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tertiary profile not found."));

        // Validate that both semesters exist for current level and session
        List<AdultTertiaryResult> currentLevelResults = resultRepository
                .findAllByCitizenCodeAndAcademicSessionAndAcademicLevelOrderBySemesterAsc(
                        profile.getCitizenCode(), profile.getAcademicSession(), profile.getCurrentLevel());

        Set<String> uploadedSemesters = currentLevelResults.stream()
                .map(r -> r.getSemester().toUpperCase())
                .collect(Collectors.toSet());

        if (!uploadedSemesters.contains("FIRST_SEMESTER") || !uploadedSemesters.contains("SECOND_SEMESTER")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Level advancement blocked: Missing results for required semesters. Complete uploads for First and Second Semester to unlock promotion to " + normalizedTargetLevel + ".");
        }

        validateLadderProgression(profile.getCurrentLevel(), normalizedTargetLevel);

        profile.setCurrentLevel(normalizedTargetLevel);
        profile.setCurrentSemester("FIRST_SEMESTER"); // Reset to First Semester for new level
        profile.setAcademicSession(nextAcademicSession.trim());
        profile.setUpdatedAt(OffsetDateTime.now());

        profileRepository.save(profile);
        log.info("Citizen '{}' advanced tertiary level from '{}' to '{}' for session '{}'",
                citizenCode, profile.getCurrentLevel(), normalizedTargetLevel, nextAcademicSession);

        return getProfile(citizenCode);
    }

    private void validateLevelGrade(String level) {
        boolean valid = UNIVERSITY_LADDER.contains(level) ||
                        POLYTECHNIC_LADDER.contains(level) ||
                        POSTGRADUATE_LADDER.contains(level);
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid tertiary level: " + level + ". Valid options include: " +
                    UNIVERSITY_LADDER + ", " + POLYTECHNIC_LADDER + ", " + POSTGRADUATE_LADDER);
        }
    }

    private void validateSemester(String semester) {
        if (!"FIRST_SEMESTER".equalsIgnoreCase(semester) && !"SECOND_SEMESTER".equalsIgnoreCase(semester)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid semester: " + semester + ". Valid options: FIRST_SEMESTER, SECOND_SEMESTER");
        }
    }

    private void validateLadderProgression(String currentLevel, String targetLevel) {
        List<String> ladder = resolveLadder(currentLevel);
        int currentIndex = ladder.indexOf(currentLevel);
        int targetIndex = ladder.indexOf(targetLevel);

        if (currentIndex == -1 || targetIndex == -1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid level progression between '" + currentLevel + "' and '" + targetLevel + "'.");
        }

        if (targetIndex != currentIndex + 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid level advancement step. Expected next level: " +
                    (currentIndex + 1 < ladder.size() ? ladder.get(currentIndex + 1) : "None"));
        }
    }

    private List<String> resolveLadder(String level) {
        if (UNIVERSITY_LADDER.contains(level)) return UNIVERSITY_LADDER;
        if (POLYTECHNIC_LADDER.contains(level)) return POLYTECHNIC_LADDER;
        if (POSTGRADUATE_LADDER.contains(level)) return POSTGRADUATE_LADDER;
        return Collections.emptyList();
    }

    private void validateAdultNinCompliance(String citizenCode) {
        if (userAuthPublicService != null && !userAuthPublicService.isAdultNinCompliant(citizenCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "NIN required: Citizens aged 18 and older must register their individual 11-digit Adult NIN to update adult records. Please upgrade your NIN at /api/citizen/nin-upgrade.");
        }
    }

    private AdultTertiaryResultDto mapToDto(AdultTertiaryResult r) {
        return AdultTertiaryResultDto.builder()
                .id(r.getId())
                .citizenCode(r.getCitizenCode())
                .academicSession(r.getAcademicSession())
                .academicLevel(r.getAcademicLevel())
                .semester(r.getSemester())
                .gpa(r.getGpa())
                .resultDocumentUrl(r.getResultDocumentUrl())
                .dateOfIssuance(r.getDateOfIssuance())
                .notes(r.getNotes())
                .createdAt(r.getCreatedAt())
                .build();
    }
}

