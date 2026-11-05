package com.goldbyte.citieye_server.citizen_profile.internal.controller;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.*;
import com.goldbyte.citieye_server.citizen_profile.internal.service.AdultEconomicService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * REST controller exposing endpoints for adult economic status, enterprise/business ownership,
 * formal/informal employment, unemployment desired interventions, retirement & elder care home placement,
 * and medical HMO coverage.
 */
@RestController
@RequestMapping("/api/adult/economic")
public class AdultEconomicController {

    private final AdultEconomicService economicService;

    public AdultEconomicController(AdultEconomicService economicService) {
        this.economicService = economicService;
    }

    private String getCurrentUserCode() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }
        return auth.getName();
    }

    @PostMapping("/profile")
    public ResponseEntity<AdultEconomicProfileDto> saveProfile(
            @Valid @RequestBody SaveAdultEconomicProfileRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultEconomicProfileDto dto = economicService.saveOrUpdateProfile(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/profile")
    public ResponseEntity<AdultEconomicProfileDto> getProfile() {
        String citizenCode = getCurrentUserCode();
        AdultEconomicProfileDto dto = economicService.getProfile(citizenCode);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/vocational")
    public ResponseEntity<AdultEconomicProfileDto> updateVocational(
            @Valid @RequestBody UpdateVocationalTrackRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultEconomicProfileDto dto = economicService.updateVocationalTrack(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/business")
    public ResponseEntity<AdultEconomicProfileDto> updateBusiness(
            @Valid @RequestBody UpdateBusinessTrackRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultEconomicProfileDto dto = economicService.updateBusinessTrack(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/employment")
    public ResponseEntity<AdultEconomicProfileDto> updateEmployment(
            @Valid @RequestBody UpdateEmploymentTrackRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultEconomicProfileDto dto = economicService.updateEmploymentTrack(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/retirement")
    public ResponseEntity<AdultEconomicProfileDto> updateRetirement(
            @Valid @RequestBody UpdateRetirementTrackRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultEconomicProfileDto dto = economicService.updateRetirementTrack(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @PatchMapping("/hmo")
    public ResponseEntity<AdultEconomicProfileDto> updateHmo(
            @Valid @RequestBody UpdateHmoTrackRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultEconomicProfileDto dto = economicService.updateHmoTrack(citizenCode, request);
        return ResponseEntity.ok(dto);
    }
}

