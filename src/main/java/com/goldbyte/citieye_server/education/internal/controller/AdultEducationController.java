package com.goldbyte.citieye_server.education.internal.controller;

import com.goldbyte.citieye_server.education.internal.dto.*;
import com.goldbyte.citieye_server.education.internal.service.AdultTertiaryService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * REST controller exposing endpoints for adult tertiary education lifecycle:
 * baseline enrollment, statement of results / transcript uploads,
 * sequential semester advancement gating, and multi-year level progression.
 */
@RestController
@RequestMapping("/api/adult/education")
public class AdultEducationController {

    private final AdultTertiaryService adultTertiaryService;

    public AdultEducationController(AdultTertiaryService adultTertiaryService) {
        this.adultTertiaryService = adultTertiaryService;
    }

    private String getCurrentUserCode() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }
        return auth.getName();
    }

    @PostMapping("/profile")
    public ResponseEntity<AdultTertiaryProfileDto> saveProfile(
            @Valid @RequestBody SaveAdultTertiaryProfileRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultTertiaryProfileDto dto = adultTertiaryService.saveOrUpdateProfile(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/profile")
    public ResponseEntity<AdultTertiaryProfileDto> getProfile() {
        String citizenCode = getCurrentUserCode();
        AdultTertiaryProfileDto dto = adultTertiaryService.getProfile(citizenCode);
        return ResponseEntity.ok(dto);
    }

    @PostMapping(value = "/semester-result", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AdultTertiaryResultDto> submitSemesterResult(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "academicSession", required = false) String academicSession,
            @RequestParam(value = "academicLevel", required = false) String academicLevel,
            @RequestParam(value = "semester", required = false) String semester,
            @RequestParam(value = "gpa", required = false) BigDecimal gpa,
            @RequestParam(value = "dateOfIssuance", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfIssuance,
            @RequestParam(value = "notes", required = false) String notes) {
        String citizenCode = getCurrentUserCode();
        AdultTertiaryResultDto dto = adultTertiaryService.submitSemesterResult(
                citizenCode, academicSession, academicLevel, semester, gpa, file, dateOfIssuance, notes);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @PostMapping("/advance-semester")
    public ResponseEntity<AdultTertiaryProfileDto> advanceSemester(
            @Valid @RequestBody AdvanceSemesterRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultTertiaryProfileDto dto = adultTertiaryService.advanceSemester(citizenCode, request.getTargetSemester());
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/advance-level")
    public ResponseEntity<AdultTertiaryProfileDto> advanceLevel(
            @Valid @RequestBody AdvanceLevelRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultTertiaryProfileDto dto = adultTertiaryService.advanceLevel(
                citizenCode, request.getTargetLevel(), request.getNextAcademicSession());
        return ResponseEntity.ok(dto);
    }
}

