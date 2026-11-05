package com.goldbyte.citieye_server.userauth.internal.controller;

import com.goldbyte.citieye_server.userauth.internal.dto.OfficerSummaryDto;
import com.goldbyte.citieye_server.userauth.internal.service.AdminOfficerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller exposing REST endpoints for administrators to query registered field officers.
 * Security is enforced via SecurityConfig for agency_admin and super_admin roles.
 */
@RestController
@RequestMapping("/api/admin/officers")
@Tag(name = "Admin Field Officers", description = "Endpoints for administrators to search and inspect registered field officers, including current employment declarations")
public class AdminOfficerController {

    private final AdminOfficerService adminOfficerService;

    public AdminOfficerController(AdminOfficerService adminOfficerService) {
        this.adminOfficerService = adminOfficerService;
    }

    /**
     * Lists registered field officers with optional filters:
     * - role: e.g. "field_officer_education", "field_officer_health", "field_officer"
     * - specialty: e.g. "EDUCATION", "HEALTH", "MEDICAL"
     * - state: e.g. "Lagos", "Edo"
     * - lga: e.g. "Ikeja", "Oredo"
     * - query: text search across name, citizenCode, email, or phone
     */
    @GetMapping
    @Operation(summary = "List registered field officers", description = "Allows administrators to query field officers with optional multi-attribute filters, including employment profile data.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved officer list"),
            @ApiResponse(responseCode = "403", description = "Forbidden - requires agency_admin or super_admin role")
    })
    public ResponseEntity<List<OfficerSummaryDto>> listOfficers(
            @Parameter(description = "Filter by assigned role") @RequestParam(required = false) String role,
            @Parameter(description = "Filter by specialty (HEALTH, MEDICAL, EDUCATION)") @RequestParam(required = false) String specialty,
            @Parameter(description = "Filter by state of residence") @RequestParam(required = false) String state,
            @Parameter(description = "Filter by LGA") @RequestParam(required = false) String lga,
            @Parameter(description = "Search query for name, code, email, phone") @RequestParam(required = false) String query
    ) {
        List<OfficerSummaryDto> officers = adminOfficerService.getFieldOfficers(role, specialty, state, lga, query);
        return ResponseEntity.ok(officers);
    }

    /**
     * Retrieves full profile details for a specific registered field officer by citizen code.
     */
    @GetMapping("/{citizenCode}")
    @Operation(summary = "Get officer details by Citizen Code", description = "Retrieves complete officer summary and current employment details for the specified officer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Officer profile retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid citizen code"),
            @ApiResponse(responseCode = "403", description = "Forbidden - requires admin privileges"),
            @ApiResponse(responseCode = "404", description = "Officer not found")
    })
    public ResponseEntity<OfficerSummaryDto> getOfficerByCode(
            @Parameter(description = "Unique citizen code of the officer (e.g. CIT-OFR-ED-ORE-000001)") @PathVariable String citizenCode
    ) {
        OfficerSummaryDto officer = adminOfficerService.getFieldOfficerByCode(citizenCode);
        return ResponseEntity.ok(officer);
    }
}
