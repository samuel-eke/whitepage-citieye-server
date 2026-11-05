package com.goldbyte.citieye_server.health.internal.controller;

import com.goldbyte.citieye_server.health.internal.dto.MaternalHealthProfileDto;
import com.goldbyte.citieye_server.health.internal.dto.SaveMaternalHealthRequest;
import com.goldbyte.citieye_server.health.internal.service.MaternalHealthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * REST controller exposing endpoints for maternal antenatal care (ANC) records.
 * Decoupled completely from marital status.
 */
@RestController
@RequestMapping("/api/adult/maternal")
public class MaternalHealthController {

    private final MaternalHealthService maternalHealthService;

    public MaternalHealthController(MaternalHealthService maternalHealthService) {
        this.maternalHealthService = maternalHealthService;
    }

    private String getCurrentUserCode() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }
        return auth.getName();
    }

    @PostMapping("/profile")
    public ResponseEntity<MaternalHealthProfileDto> saveProfile(
            @Valid @RequestBody SaveMaternalHealthRequest request) {
        String citizenCode = getCurrentUserCode();
        MaternalHealthProfileDto dto = maternalHealthService.saveOrUpdateProfile(citizenCode, request);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/profile")
    public ResponseEntity<MaternalHealthProfileDto> getProfile() {
        String citizenCode = getCurrentUserCode();
        MaternalHealthProfileDto dto = maternalHealthService.getProfile(citizenCode);
        return ResponseEntity.ok(dto);
    }
}

