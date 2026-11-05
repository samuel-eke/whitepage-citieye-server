package com.goldbyte.citieye_server.education.internal.service;

import com.goldbyte.citieye_server.education.internal.dto.*;
import com.goldbyte.citieye_server.education.internal.model.ChildAcademicProfile;
import com.goldbyte.citieye_server.education.internal.model.ChildTermResult;
import com.goldbyte.citieye_server.education.internal.repo.ChildAcademicProfileRepository;
import com.goldbyte.citieye_server.education.internal.repo.ChildTermResultRepository;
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
 * Service managing child academic progression, baseline enrollment,
 * self-reported term result uploads, sequential term gating, and strict 3-term promotion validation.
 */
@Service
public class ChildAcademicService {

    private static final Logger log = LoggerFactory.getLogger(ChildAcademicService.class);

    private static final List<String> NIGERIAN_EDUCATION_LADDER = List.of(
            "NURSERY_1", "NURSERY_2", "NURSERY_3",
            "PRIMARY_1", "PRIMARY_2", "PRIMARY_3", "PRIMARY_4", "PRIMARY_5", "PRIMARY_6",
            "JSS_1", "JSS_2", "JSS_3",
            "SS_1", "SS_2", "SS_3"
    );

    private final ChildAcademicProfileRepository profileRepository;
    private final ChildTermResultRepository termResultRepository;
    private final FileStorageService fileStorageService;

    public ChildAcademicService(
            ChildAcademicProfileRepository profileRepository,
            ChildTermResultRepository termResultRepository,
            FileStorageService fileStorageService) {
        this.profileRepository = profileRepository;
        this.termResultRepository = termResultRepository;
        this.fileStorageService = fileStorageService;
    }

    /**
     * Initializes or updates a child's academic profile (baseline school enrollment).
     * No retroactive historical class results are required.
     */
    @Transactional
    public ChildAcademicProfileDto saveOrUpdateProfile(String citizenCode, SaveChildAcademicProfileRequest req) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        String normalizedClass = req.getCurrentClass().trim().toUpperCase();
        if (!NIGERIAN_EDUCATION_LADDER.contains(normalizedClass)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid class grade: " + normalizedClass + ". Valid grades: " + NIGERIAN_EDUCATION_LADDER);
        }

        ChildAcademicProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseGet(() -> {
                    ChildAcademicProfile p = new ChildAcademicProfile();
                    p.setCitizenCode(citizenCode.trim());
                    p.setCreatedAt(OffsetDateTime.now());
                    return p;
                });

        profile.setSchoolName(req.getSchoolName().trim());
        profile.setEnrollmentDate(req.getEnrollmentDate());
        profile.setCurrentClass(normalizedClass);
        profile.setCurrentTerm(req.getCurrentTerm() != null ? req.getCurrentTerm() : 1);
        profile.setAcademicSession(req.getAcademicSession().trim());
        profile.setSchoolState(req.getSchoolState() != null ? req.getSchoolState().trim() : null);
        profile.setSchoolLga(req.getSchoolLga() != null ? req.getSchoolLga().trim() : null);
        profile.setUpdatedAt(OffsetDateTime.now());

        ChildAcademicProfile saved = profileRepository.save(profile);
        return getProfile(saved.getCitizenCode());
    }

    /**
     * Retrieves the child's academic profile, current term progress, and term results.
     */
    @Transactional(readOnly = true)
    public ChildAcademicProfileDto getProfile(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        ChildAcademicProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Child academic profile not found for citizen: " + citizenCode));

        List<ChildTermResult> results = termResultRepository
                .findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc(profile.getCitizenCode());

        List<Integer> completedTerms = results.stream()
                .filter(r -> r.getAcademicSession() != null &&
                             r.getAcademicSession().equalsIgnoreCase(profile.getAcademicSession()) &&
                             r.getClassGrade() != null &&
                             r.getClassGrade().equalsIgnoreCase(profile.getCurrentClass()))
                .map(ChildTermResult::getTermNumber)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        boolean isPromotionEligible = completedTerms.containsAll(List.of(1, 2, 3));

        List<ChildTermResultDto> resultDtos = results.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());

        return ChildAcademicProfileDto.builder()
                .id(profile.getId())
                .citizenCode(profile.getCitizenCode())
                .schoolName(profile.getSchoolName())
                .enrollmentDate(profile.getEnrollmentDate())
                .currentClass(profile.getCurrentClass())
                .currentTerm(profile.getCurrentTerm())
                .academicSession(profile.getAcademicSession())
                .schoolState(profile.getSchoolState())
                .schoolLga(profile.getSchoolLga())
                .completedTermsForSession(completedTerms)
                .isPromotionEligible(isPromotionEligible)
                .termResults(resultDtos)
                .build();
    }

    /**
     * Submits a self-reported term result with score and report card document attachment.
     */
    @Transactional
    public ChildTermResultDto submitTermResult(
            String citizenCode,
            Integer termNumber,
            BigDecimal aggregateScore,
            MultipartFile resultCardFile,
            LocalDate dateOfIssuance,
            String notes) {

        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (termNumber == null || termNumber < 1 || termNumber > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Term number must be 1, 2, or 3.");
        }
        if (aggregateScore == null || aggregateScore.compareTo(BigDecimal.ZERO) < 0 || aggregateScore.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aggregate score must be between 0.00 and 100.00.");
        }
        if (resultCardFile == null || resultCardFile.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report card document file (PDF or image) is required.");
        }

        ChildAcademicProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Child must have an active academic profile before submitting term results."));

        String storedFileUrl = fileStorageService.storeFile(resultCardFile);

        ChildTermResult result = termResultRepository.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
                profile.getCitizenCode(), profile.getAcademicSession(), profile.getCurrentClass(), termNumber)
                .orElseGet(() -> {
                    ChildTermResult r = new ChildTermResult();
                    r.setCitizenCode(profile.getCitizenCode());
                    r.setAcademicSession(profile.getAcademicSession());
                    r.setClassGrade(profile.getCurrentClass());
                    r.setTermNumber(termNumber);
                    r.setCreatedAt(OffsetDateTime.now());
                    return r;
                });

        result.setAggregateScore(aggregateScore);
        result.setResultDocumentUrl(storedFileUrl);
        result.setDateOfIssuance(dateOfIssuance != null ? dateOfIssuance : LocalDate.now());
        result.setNotes(notes);

        ChildTermResult saved = termResultRepository.save(result);
        log.info("Saved term result: citizen='{}', session='{}', class='{}', term={}",
                profile.getCitizenCode(), profile.getAcademicSession(), profile.getCurrentClass(), termNumber);

        return mapToDto(saved);
    }

    /**
     * Gate 1: Sequential Term Advancement.
     * User can only advance to Term 2 if Term 1 result is uploaded; can only advance to Term 3 if Term 2 is uploaded.
     */
    @Transactional
    public ChildAcademicProfileDto advanceTerm(String citizenCode, Integer targetTerm) {
        if (targetTerm == null || targetTerm < 1 || targetTerm > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target term must be 1, 2, or 3.");
        }

        ChildAcademicProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Academic profile not found."));

        if (targetTerm.equals(profile.getCurrentTerm())) {
            return getProfile(citizenCode);
        }

        if (targetTerm == 2) {
            boolean hasTerm1 = termResultRepository.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
                    profile.getCitizenCode(), profile.getAcademicSession(), profile.getCurrentClass(), 1).isPresent();
            if (!hasTerm1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Term advancement blocked: You must upload Term 1 result before changing to Term 2.");
            }
        } else if (targetTerm == 3) {
            boolean hasTerm2 = termResultRepository.findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
                    profile.getCitizenCode(), profile.getAcademicSession(), profile.getCurrentClass(), 2).isPresent();
            if (!hasTerm2) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Term advancement blocked: You must upload Term 2 result before changing to Term 3.");
            }
        }

        profile.setCurrentTerm(targetTerm);
        profile.setUpdatedAt(OffsetDateTime.now());
        profileRepository.save(profile);

        return getProfile(citizenCode);
    }

    /**
     * Gate 2: Annual Class Promotion.
     * Student is ONLY allowed to advance to next class if Term 1, 2, and 3 results are ALL available.
     */
    @Transactional
    public ChildAcademicProfileDto promoteClass(String citizenCode, String targetClass, String nextAcademicSession) {
        if (targetClass == null || targetClass.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target class is required.");
        }
        if (nextAcademicSession == null || nextAcademicSession.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Next academic session is required.");
        }

        ChildAcademicProfile profile = profileRepository.findByCitizenCode(citizenCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Academic profile not found."));

        // Evaluate all 3 terms present
        List<ChildTermResult> currentSessionResults = termResultRepository
                .findAllByCitizenCodeAndAcademicSessionAndClassGradeOrderByTermNumberAsc(
                        profile.getCitizenCode(), profile.getAcademicSession(), profile.getCurrentClass());

        Set<Integer> recordedTerms = currentSessionResults.stream()
                .map(ChildTermResult::getTermNumber)
                .collect(Collectors.toSet());

        if (!recordedTerms.containsAll(Set.of(1, 2, 3))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Promotion blocked: Missing results for required terms. Complete uploads for Term 1, 2, and 3 to unlock promotion.");
        }

        String normalizedTargetClass = targetClass.trim().toUpperCase();
        validateLadderPromotion(profile.getCurrentClass(), normalizedTargetClass);

        profile.setCurrentClass(normalizedTargetClass);
        profile.setCurrentTerm(1); // Reset to Term 1 for the new class
        profile.setAcademicSession(nextAcademicSession.trim());
        profile.setUpdatedAt(OffsetDateTime.now());

        profileRepository.save(profile);
        log.info("Citizen '{}' promoted from '{}' to '{}' for session '{}'",
                citizenCode, profile.getCurrentClass(), normalizedTargetClass, nextAcademicSession);

        return getProfile(citizenCode);
    }

    private void validateLadderPromotion(String currentClass, String targetClass) {
        int currentIndex = NIGERIAN_EDUCATION_LADDER.indexOf(currentClass);
        int targetIndex = NIGERIAN_EDUCATION_LADDER.indexOf(targetClass);

        if (currentIndex == -1 || targetIndex == -1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid class progression between '" + currentClass + "' and '" + targetClass + "'.");
        }

        // Special Nigerian accommodation: Primary 5 to JSS 1 (skipping Primary 6) is permitted
        if ("PRIMARY_5".equalsIgnoreCase(currentClass) && "JSS_1".equalsIgnoreCase(targetClass)) {
            return;
        }

        if (targetIndex != currentIndex + 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid promotion ladder step. Expected next class: " +
                    (currentIndex + 1 < NIGERIAN_EDUCATION_LADDER.size() ? NIGERIAN_EDUCATION_LADDER.get(currentIndex + 1) : "None"));
        }
    }

    private ChildTermResultDto mapToDto(ChildTermResult result) {
        return ChildTermResultDto.builder()
                .id(result.getId())
                .citizenCode(result.getCitizenCode())
                .academicSession(result.getAcademicSession())
                .classGrade(result.getClassGrade())
                .termNumber(result.getTermNumber())
                .aggregateScore(result.getAggregateScore())
                .resultDocumentUrl(result.getResultDocumentUrl())
                .dateOfIssuance(result.getDateOfIssuance())
                .notes(result.getNotes())
                .createdAt(result.getCreatedAt())
                .build();
    }
}
