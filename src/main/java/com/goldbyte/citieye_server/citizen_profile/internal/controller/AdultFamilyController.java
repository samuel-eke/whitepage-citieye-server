package com.goldbyte.citieye_server.citizen_profile.internal.controller;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.AdultFamilyProfileDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.SaveAdultFamilyProfileRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.service.AdultFamilyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * REST controller exposing endpoints for adult marital status and family demographics.
 */
@RestController
@RequestMapping("/api/adult/family")
public class AdultFamilyController {

    private final AdultFamilyService familyService;

    public AdultFamilyController(AdultFamilyService familyService) {
        this.familyService = familyService;
    }

    private String getCurrentUserCode() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }
        return auth.getName();
    }

    @PostMapping("/profile")
    public ResponseEntity<AdultFamilyProfileDto> saveProfile(
            @Valid @RequestBody SaveAdultFamilyProfileRequest request) {
        String citizenCode = getCurrentUserCode();
        AdultFamilyProfileDto dto = familyService.saveOrUpdateProfile(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/profile")
    public ResponseEntity<AdultFamilyProfileDto> getProfile() {
        String citizenCode = getCurrentUserCode();
        AdultFamilyProfileDto dto = familyService.getProfile(citizenCode);
        return ResponseEntity.ok(dto);
    }
}

