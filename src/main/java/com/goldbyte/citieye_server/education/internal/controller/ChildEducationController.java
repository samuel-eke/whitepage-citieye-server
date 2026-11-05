package com.goldbyte.citieye_server.education.internal.controller;

import com.goldbyte.citieye_server.education.internal.dto.*;
import com.goldbyte.citieye_server.education.internal.service.ChildAcademicService;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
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
 * Controller exposing endpoints for child academic lifecycle management:
 * baseline enrollment, self-reported term result uploads, sequential term gating,
 * and annual class promotion validation.
 */
@RestController
@RequestMapping("/api/child/education")
public class ChildEducationController {

    private final ChildAcademicService childAcademicService;
    private final UserAuthPublicService userAuthPublicService;

    public ChildEducationController(
            ChildAcademicService childAcademicService,
            UserAuthPublicService userAuthPublicService) {
        this.childAcademicService = childAcademicService;
        this.userAuthPublicService = userAuthPublicService;
    }

    private String getCallerCitizenCode(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }
        return auth.getName();
    }

    private String resolveAndAuthorizeTarget(String childCode, Authentication auth) {
        String callerCode = getCallerCitizenCode(auth);
        String targetCode = (childCode != null && !childCode.isBlank()) ? childCode.trim() : callerCode;

        if (!userAuthPublicService.isAuthorizedForChild(callerCode, targetCode, auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Not authorized to access or modify educational records for this minor citizen.");
        }
        return targetCode;
    }

    @PostMapping("/profile")
    public ResponseEntity<ChildAcademicProfileDto> saveProfile(
            @Valid @RequestBody SaveChildAcademicProfileRequest request,
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        ChildAcademicProfileDto result = childAcademicService.saveOrUpdateProfile(targetCode, request);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/profile")
    public ResponseEntity<ChildAcademicProfileDto> getProfile(
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        ChildAcademicProfileDto result = childAcademicService.getProfile(targetCode);
        return ResponseEntity.ok(result);
    }

    @PostMapping(value = "/term-result", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ChildTermResultDto> submitTermResult(
            @RequestParam("termNumber") Integer termNumber,
            @RequestParam("aggregateScore") BigDecimal aggregateScore,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "dateOfIssuance", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfIssuance,
            @RequestParam(value = "notes", required = false) String notes,
            @RequestParam(value = "childCode", required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        ChildTermResultDto result = childAcademicService.submitTermResult(
                targetCode, termNumber, aggregateScore, file, dateOfIssuance, notes);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @PostMapping("/advance-term")
    public ResponseEntity<ChildAcademicProfileDto> advanceTerm(
            @Valid @RequestBody AdvanceTermRequest request,
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        ChildAcademicProfileDto result = childAcademicService.advanceTerm(targetCode, request.getTargetTerm());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/promote")
    public ResponseEntity<ChildAcademicProfileDto> promoteClass(
            @Valid @RequestBody PromoteClassRequest request,
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        ChildAcademicProfileDto result = childAcademicService.promoteClass(
                targetCode, request.getTargetClass(), request.getNextAcademicSession());
        return ResponseEntity.ok(result);
    }
}

