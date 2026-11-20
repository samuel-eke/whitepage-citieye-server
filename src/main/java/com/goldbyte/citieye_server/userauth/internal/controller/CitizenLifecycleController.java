package com.goldbyte.citieye_server.userauth.internal.controller;

import com.goldbyte.citieye_server.userauth.internal.dto.CitizenDependentDto;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenLifecycleStatusDto;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenLoginResponse;
import com.goldbyte.citieye_server.userauth.internal.dto.NinUpgradeRequest;
import com.goldbyte.citieye_server.userauth.internal.service.CitizenLifecycleService;
import com.goldbyte.citieye_server.userauth.internal.service.CitizenLoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controller exposing REST endpoints for citizen dynamic lifecycle workflows,
 * 1:N parent-dependent account lookups, adult NIN upgrade transitions,
 * and zero-latency client state hydration.
 */
@RestController
@RequestMapping("/api/citizen")
@Tag(name = "Citizen Lifecycle & Dependents", description = "Endpoints for dynamic lifecycle queries, dependents management, and NIN upgrades")
public class CitizenLifecycleController {

    @Autowired
    private CitizenLifecycleService citizenLifecycleService;

    @Autowired
    private CitizenLoginService citizenLoginService;

    /**
     * Retrieves the complete citizen profile, demographics, vitals, and cohort placement
     * for the authenticated citizen.
     */
    @GetMapping("/profile")
    @Operation(summary = "Get citizen profile", description = "Returns full profile, demographics, vitals, and cohort placement for the authenticated citizen")
    public ResponseEntity<?> getProfile() {
        String citizenCode = getAuthenticatedCitizenCode();
        if (citizenCode == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Authentication required to query profile"));
        }

        try {
            CitizenLoginResponse profile = citizenLoginService.getProfileByCitizenCode(citizenCode);
            if (profile == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Citizen profile not found for code: " + citizenCode));
            }
            return ResponseEntity.ok(profile);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to retrieve citizen profile: " + e.getMessage()));
        }
    }

    /**
     * Retrieves all minor dependents linked to the authenticated parent/guardian's NIN.
     */
    @GetMapping("/dependents")
    @Operation(summary = "Get dependents", description = "Returns all minor accounts registered under the authenticated parent's NIN")
    public ResponseEntity<?> getDependents() {
        String citizenCode = getAuthenticatedCitizenCode();
        if (citizenCode == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Authentication required to query dependents"));
        }

        try {
            List<CitizenDependentDto> dependents = citizenLifecycleService.getDependents(citizenCode);
            return ResponseEntity.ok(dependents);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to retrieve dependents: " + e.getMessage()));
        }
    }

    /**
     * Upgrades an account upon reaching age 16+ by recording the user's verified personal Adult NIN.
     * Issues an updated JWT token containing new demographic claims.
     */
    @PutMapping("/nin-upgrade")
    @Operation(summary = "Upgrade adult NIN", description = "Enables a youth aged 16+ to register their personal Adult NIN")
    public ResponseEntity<?> upgradeAdultNin(@Valid @RequestBody NinUpgradeRequest request) {
        String citizenCode = getAuthenticatedCitizenCode();
        if (citizenCode == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Authentication required to upgrade NIN"));
        }

        try {
            String refreshedToken = citizenLifecycleService.upgradeAdultNin(citizenCode, request.getNin());
            return ResponseEntity.ok(Map.of(
                    "message", "Adult NIN upgraded successfully",
                    "data", refreshedToken
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to upgrade NIN: " + e.getMessage()));
        }
    }

    /**
     * Returns an instantaneous snapshot of the citizen's demographic, age, and cohort lifecycle status.
     */
    @GetMapping("/lifecycle-status")
    @Operation(summary = "Get lifecycle status", description = "Returns the citizen's current age, cohort, and transition flags")
    public ResponseEntity<?> getLifecycleStatus() {
        String citizenCode = getAuthenticatedCitizenCode();
        if (citizenCode == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Authentication required to query lifecycle status"));
        }

        try {
            CitizenLifecycleStatusDto status = citizenLifecycleService.getLifecycleStatus(citizenCode);
            return ResponseEntity.ok(status);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to resolve lifecycle status: " + e.getMessage()));
        }
    }

    private String getAuthenticatedCitizenCode() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            return null;
        }
        return auth.getName();
    }
}

