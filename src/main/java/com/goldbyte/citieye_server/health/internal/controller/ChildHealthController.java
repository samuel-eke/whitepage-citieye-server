package com.goldbyte.citieye_server.health.internal.controller;

import com.goldbyte.citieye_server.health.internal.dto.*;
import com.goldbyte.citieye_server.health.internal.service.ChildHealthService;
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

import java.time.LocalDate;
import java.util.List;

/**
 * Controller exposing endpoints for child pediatric health:
 * routine EPI immunization logs with card upload and clinical hospital encounter tracking.
 */
@RestController
@RequestMapping("/api/child/health")
public class ChildHealthController {

    private final ChildHealthService childHealthService;
    private final UserAuthPublicService userAuthPublicService;

    public ChildHealthController(
            ChildHealthService childHealthService,
            UserAuthPublicService userAuthPublicService) {
        this.childHealthService = childHealthService;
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
                    "Not authorized to access or modify pediatric health records for this minor citizen.");
        }
        return targetCode;
    }

    @PostMapping(value = "/immunizations", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ChildImmunizationDto> logImmunization(
            @RequestParam("vaccineName") String vaccineName,
            @RequestParam("dateAdministered") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateAdministered,
            @RequestParam("facilityName") String facilityName,
            @RequestParam(value = "batchNumber", required = false) String batchNumber,
            @RequestParam(value = "cardPhoto", required = false) MultipartFile cardPhoto,
            @RequestParam(value = "childCode", required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);

        LogImmunizationRequest req = LogImmunizationRequest.builder()
                .vaccineName(vaccineName)
                .dateAdministered(dateAdministered)
                .facilityName(facilityName)
                .batchNumber(batchNumber)
                .build();

        ChildImmunizationDto result = childHealthService.logImmunization(targetCode, req, cardPhoto);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping("/immunizations")
    public ResponseEntity<List<ChildImmunizationDto>> getImmunizations(
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        List<ChildImmunizationDto> result = childHealthService.getImmunizations(targetCode);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/encounters")
    public ResponseEntity<ChildClinicalEncounterDto> logClinicalEncounter(
            @Valid @RequestBody LogClinicalEncounterRequest request,
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        ChildClinicalEncounterDto result = childHealthService.logClinicalEncounter(targetCode, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping("/encounters")
    public ResponseEntity<List<ChildClinicalEncounterDto>> getClinicalEncounters(
            @RequestParam(required = false) String childCode) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String targetCode = resolveAndAuthorizeTarget(childCode, auth);
        List<ChildClinicalEncounterDto> result = childHealthService.getClinicalEncounters(targetCode);
        return ResponseEntity.ok(result);
    }
}

