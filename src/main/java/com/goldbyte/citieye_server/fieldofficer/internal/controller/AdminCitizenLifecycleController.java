package com.goldbyte.citieye_server.fieldofficer.internal.controller;

import com.goldbyte.citieye_server.fieldofficer.internal.dto.AdminCitizenLifecycleViewDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Date;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;

/**
 * REST controller providing platform administrators with a complete, aggregated
 * view of a citizen's dynamic lifecycle profile, including household demographics,
 * maternal antenatal status, and senior citizen adult care home placement preferences.
 */
@RestController
@RequestMapping("/api/admin/citizens")
@Tag(name = "Admin Citizen Lifecycle", description = "Endpoints for administrators to inspect full citizen lifecycle and welfare details")
public class AdminCitizenLifecycleController {

    @PersistenceContext
    private EntityManager em;

    public AdminCitizenLifecycleController(EntityManager em) {
        this.em = em;
    }

    /**
     * Retrieves full consolidated lifecycle profile for a specific citizen.
     * Restricted to agency_admin and super_admin roles.
     */
    @GetMapping("/{citizenCode}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get full citizen lifecycle profile", description = "Aggregates identity, lifecycle transition status, household demographics, maternal health, and senior care home preferences")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved citizen profile"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - requires agency_admin or super_admin role"),
            @ApiResponse(responseCode = "404", description = "Citizen not found")
    })
    public ResponseEntity<AdminCitizenLifecycleViewDto> getCitizenLifecycleProfile(@PathVariable String citizenCode) {
        verifyAdminAccess();

        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        String cleanCode = citizenCode.trim();

        // 1. Fetch Core Identity from auth.users_auth
        @SuppressWarnings("unchecked")
        List<Object[]> authRows = em.createNativeQuery(
                "SELECT citizen_code, first_name, middle_name, last_name, phone_number, email, " +
                "date_of_birth, gender, state_of_origin, state_of_residence, lga, residence_lga, address, " +
                "nin, parent_nin, created_at " +
                "FROM auth.users_auth WHERE citizen_code = :code"
        ).setParameter("code", cleanCode).getResultList();

        if (authRows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No citizen registered with code: " + cleanCode);
        }

        Object[] authRow = authRows.get(0);
        AdminCitizenLifecycleViewDto.AdminCitizenLifecycleViewDtoBuilder builder = AdminCitizenLifecycleViewDto.builder();

        String code = safeStr(authRow[0]);
        String first = safeStr(authRow[1]);
        String middle = safeStr(authRow[2]);
        String last = safeStr(authRow[3]);
        builder.citizenCode(code);
        builder.firstName(first);
        builder.middleName(middle);
        builder.lastName(last);
        builder.fullName(buildFullName(first, middle, last));
        builder.phoneNumber(safeStr(authRow[4]));
        builder.email(safeStr(authRow[5]));

        LocalDate dob = null;
        if (authRow[6] instanceof Date d) {
            dob = d.toLocalDate();
        } else if (authRow[6] instanceof LocalDate ld) {
            dob = ld;
        }
        builder.dateOfBirth(dob);

        int age = dob != null ? Period.between(dob, LocalDate.now()).getYears() : 0;
        builder.age(age);
        String gender = safeStr(authRow[7]);
        builder.gender(gender);
        builder.stateOfOrigin(safeStr(authRow[8]));
        builder.stateOfResidence(safeStr(authRow[9]));
        builder.lga(safeStr(authRow[10]));
        builder.residenceLga(safeStr(authRow[11]));
        builder.address(safeStr(authRow[12]));

        String nin = safeStr(authRow[13]);
        String parentNin = safeStr(authRow[14]);
        builder.nin(nin.isBlank() ? null : nin);
        builder.parentNin(parentNin.isBlank() ? null : parentNin);
        builder.registeredAt(authRow[15] != null ? authRow[15].toString() : null);

        // 2. Lifecycle & Milestone Transitions
        boolean isMinor = age < 16;
        boolean inGrace = age >= 16 && age < 18;
        boolean isAdult = age >= 18;
        boolean hasNin = !nin.isBlank();
        boolean isNinRequired = isAdult && !hasNin;

        String cohortName;
        if (isMinor) {
            cohortName = "MINOR";
        } else if (inGrace) {
            cohortName = "TRANSITIONING_ADULT";
        } else {
            cohortName = "FEMALE".equalsIgnoreCase(gender) ? "ADULT_FEMALE" : "ADULT_MALE";
        }
        builder.cohortName(cohortName);
        builder.isMinor(isMinor);
        builder.isInGracePeriod(inGrace);
        builder.isAdult(isAdult);
        builder.hasNin(hasNin);
        builder.isNinRequired(isNinRequired);

        String transitionMessage;
        if (isMinor) {
            transitionMessage = "Minor dependent account (linked to parent/guardian NIN)";
        } else if (inGrace) {
            transitionMessage = hasNin
                    ? "Transitioning adult (Adult NIN provided)"
                    : "Age-16 Milestone: Citizen reached transition age (in 2-year grace period until age 18)";
        } else {
            transitionMessage = hasNin
                    ? "Adult citizen profile active"
                    : "Adult Action Required: Citizen is 18+ and has not provided personal Adult NIN";
        }
        builder.transitionMessage(transitionMessage);

        // Dependents Count (if parent)
        if (hasNin) {
            Number count = (Number) em.createNativeQuery(
                    "SELECT COUNT(*) FROM auth.users_auth WHERE parent_nin = :nin"
            ).setParameter("nin", nin).getSingleResult();
            builder.dependentsCount(count != null ? count.intValue() : 0);
        } else {
            builder.dependentsCount(0);
        }

        // 3. Family Demographics from citizen_profile.adult_family_profiles
        try {
            @SuppressWarnings("unchecked")
            List<Object[]> familyRows = em.createNativeQuery(
                    "SELECT marital_status, number_of_wives, has_children, number_of_children " +
                    "FROM citizen_profile.adult_family_profiles WHERE citizen_code = :code"
            ).setParameter("code", cleanCode).getResultList();

            if (!familyRows.isEmpty()) {
                Object[] fr = familyRows.get(0);
                builder.maritalStatus(safeStr(fr[0]));
                builder.numberOfWives(fr[1] != null ? ((Number) fr[1]).intValue() : null);
                builder.hasChildren(fr[2] != null ? (Boolean) fr[2] : false);
                builder.numberOfChildren(fr[3] != null ? ((Number) fr[3]).intValue() : 0);
            }
        } catch (Exception ignored) {}

        // 4. Economic Profile & Social Welfare (Track E Care Home) from citizen_profile.adult_economic_profiles
        try {
            @SuppressWarnings("unchecked")
            List<Object[]> econRows = em.createNativeQuery(
                    "SELECT is_undergoing_vocational_training, vocational_trade_kind, vocational_center_name, " +
                    "vocational_center_location, vocational_duration_months, has_business, business_name, " +
                    "business_nature, is_cac_registered, cac_registration_number, is_employed, employer_name, " +
                    "employer_address, nature_of_employment, is_unemployed, desired_next_step, is_retired, " +
                    "pension_provider_name, interested_in_adult_care_home, has_hmo, hmo_provider_name, hmo_policy_number " +
                    "FROM citizen_profile.adult_economic_profiles WHERE citizen_code = :code"
            ).setParameter("code", cleanCode).getResultList();

            if (!econRows.isEmpty()) {
                Object[] er = econRows.get(0);
                builder.isUndergoingVocationalTraining(er[0] != null ? (Boolean) er[0] : false);
                builder.tradeSkillKind(safeStr(er[1]));
                builder.trainingCenterName(safeStr(er[2]));
                builder.trainingCenterLocation(safeStr(er[3]));
                builder.trainingDurationMonths(er[4] != null ? ((Number) er[4]).intValue() : null);

                builder.hasBusiness(er[5] != null ? (Boolean) er[5] : false);
                builder.businessName(safeStr(er[6]));
                builder.businessNature(safeStr(er[7]));
                builder.isCacRegistered(er[8] != null ? (Boolean) er[8] : false);
                builder.cacRegistrationNumber(safeStr(er[9]));

                builder.isEmployed(er[10] != null ? (Boolean) er[10] : false);
                builder.employerName(safeStr(er[11]));
                builder.employerAddress(safeStr(er[12]));
                builder.natureOfEmployment(safeStr(er[13]));

                builder.isUnemployed(er[14] != null ? (Boolean) er[14] : false);
                builder.desiredNextStep(safeStr(er[15]));

                // Senior Care Home & Pension
                builder.isRetired(er[16] != null ? (Boolean) er[16] : false);
                builder.pensionProviderName(safeStr(er[17]));
                builder.interestedInAdultCareHome(er[18] != null ? (Boolean) er[18] : false);

                // HMO
                builder.hasHmo(er[19] != null ? (Boolean) er[19] : false);
                builder.hmoProviderName(safeStr(er[20]));
                builder.hmoPolicyNumber(safeStr(er[21]));
            }
        } catch (Exception ignored) {}

        // 5. Maternal Health & Antenatal Tracker from health.maternal_health_profiles
        try {
            @SuppressWarnings("unchecked")
            List<Object[]> matRows = em.createNativeQuery(
                    "SELECT is_pregnant, has_started_antenatal, antenatal_hospital_name, " +
                    "estimated_due_date, trimester, high_risk_pregnancy_flag, anc_visits_count, notes " +
                    "FROM health.maternal_health_profiles WHERE citizen_code = :code"
            ).setParameter("code", cleanCode).getResultList();

            if (!matRows.isEmpty()) {
                Object[] mr = matRows.get(0);
                builder.isPregnant(mr[0] != null ? (Boolean) mr[0] : false);
                builder.hasStartedAntenatal(mr[1] != null ? (Boolean) mr[1] : false);
                builder.antenatalHospitalName(safeStr(mr[2]));
                if (mr[3] instanceof Date md) {
                    builder.estimatedDueDate(md.toLocalDate());
                } else if (mr[3] instanceof LocalDate mld) {
                    builder.estimatedDueDate(mld);
                }
                builder.trimester(mr[4] != null ? ((Number) mr[4]).intValue() : null);
                builder.highRiskPregnancyFlag(mr[5] != null ? (Boolean) mr[5] : false);
                builder.ancVisitsCount(mr[6] != null ? ((Number) mr[6]).intValue() : 0);
                builder.maternalNotes(safeStr(mr[7]));
            }
        } catch (Exception ignored) {}

        // 6. Education Details (Tertiary or Basic/Secondary)
        try {
            @SuppressWarnings("unchecked")
            List<Object[]> tertRows = em.createNativeQuery(
                    "SELECT institution_name, institution_type, course_of_study, current_level, " +
                    "current_semester, academic_session " +
                    "FROM education.adult_tertiary_profiles WHERE citizen_code = :code"
            ).setParameter("code", cleanCode).getResultList();

            if (!tertRows.isEmpty()) {
                Object[] tr = tertRows.get(0);
                builder.tertiaryInstitutionName(safeStr(tr[0]));
                builder.tertiaryInstitutionType(safeStr(tr[1]));
                builder.tertiaryCourseOfStudy(safeStr(tr[2]));
                builder.tertiaryCurrentLevel(safeStr(tr[3]));
                builder.tertiaryCurrentSemester(safeStr(tr[4]));
                builder.tertiaryAcademicSession(safeStr(tr[5]));
            } else {
                @SuppressWarnings("unchecked")
                List<Object[]> childRows = em.createNativeQuery(
                        "SELECT school_name, current_class_grade " +
                        "FROM education.child_academic_profiles WHERE citizen_code = :code"
                ).setParameter("code", cleanCode).getResultList();

                if (!childRows.isEmpty()) {
                    Object[] cr = childRows.get(0);
                    builder.schoolName(safeStr(cr[0]));
                    builder.currentClassGrade(safeStr(cr[1]));
                }
            }
        } catch (Exception ignored) {}

        return ResponseEntity.ok(builder.build());
    }

    private void verifyAdminAccess() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }

        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> {
            String role = a.getAuthority();
            return "agency_admin".equalsIgnoreCase(role) ||
                   "ROLE_agency_admin".equalsIgnoreCase(role) ||
                   "super_admin".equalsIgnoreCase(role) ||
                   "ROLE_super_admin".equalsIgnoreCase(role);
        });

        if (!isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Access denied. Requires agency_admin or super_admin role.");
        }
    }

    private String safeStr(Object obj) {
        return obj != null ? obj.toString().trim() : "";
    }

    private String buildFullName(String first, String middle, String last) {
        StringBuilder sb = new StringBuilder();
        if (!first.isBlank()) sb.append(first).append(" ");
        if (!middle.isBlank()) sb.append(middle).append(" ");
        if (!last.isBlank()) sb.append(last);
        return sb.toString().trim();
    }
}

