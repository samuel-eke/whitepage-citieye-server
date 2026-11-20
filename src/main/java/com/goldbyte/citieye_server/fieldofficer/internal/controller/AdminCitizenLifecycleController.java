package com.goldbyte.citieye_server.fieldofficer.internal.controller;

import com.goldbyte.citieye_server.analytics.internal.dto.PagedResult;
import com.goldbyte.citieye_server.fieldofficer.internal.dto.AdminCitizenLifecycleViewDto;
import com.goldbyte.citieye_server.fieldofficer.internal.dto.AdminDomainCitizenListItemDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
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
import java.util.ArrayList;
import java.util.HashMap;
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

    private record AdminAccessContext(boolean isSuperAdmin, String stateOfResidence) {}

    /**
     * Lists citizens with rich domain filtering across Education, Health, HR & Jobs, and Pension.
     * Accessible to super_admin (nationwide) and agency_admin (scoped to state of residence).
     */
    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List domain citizens with advanced filters",
               description = "Returns paginated citizen records with domain-specific columns for Education, Health, HR & Jobs, and Pension")
    public ResponseEntity<PagedResult<AdminDomainCitizenListItemDto>> listDomainCitizens(
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String lga,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String educationalLevel,
            @RequestParam(required = false) Boolean isPregnant,
            @RequestParam(required = false) Boolean hasHmo,
            @RequestParam(required = false) String bloodGroup,
            @RequestParam(required = false) String bloodGenotype,
            @RequestParam(required = false) Boolean chronicCondition,
            @RequestParam(required = false) String employmentTrack,
            @RequestParam(required = false) String cacStatus,
            @RequestParam(required = false) String unemployedDesiredNextStep,
            @RequestParam(required = false) String pensionStatus,
            @RequestParam(required = false) Boolean isRetired,
            @RequestParam(required = false) Boolean interestedInAdultCareHome,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        AdminAccessContext adminCtx = resolveAdminAccessContext();

        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();

        // Enforce state scoping for agency_admin
        if (!adminCtx.isSuperAdmin() && adminCtx.stateOfResidence() != null && !adminCtx.stateOfResidence().isBlank()) {
            where.append(" AND (cs.state_of_residence = :scopedState OR cs.state_of_origin = :scopedState)");
            params.put("scopedState", adminCtx.stateOfResidence());
        } else if (state != null && !state.isBlank()) {
            where.append(" AND (cs.state_of_residence = :stateParam OR cs.state_of_origin = :stateParam)");
            params.put("stateParam", state.trim());
        }

        if (lga != null && !lga.isBlank()) {
            where.append(" AND (cs.lga ILIKE :lgaParam OR cs.residence_lga ILIKE :lgaParam)");
            params.put("lgaParam", "%" + lga.trim() + "%");
        }

        if (gender != null && !gender.isBlank()) {
            where.append(" AND LOWER(cs.gender) = LOWER(:genderParam)");
            params.put("genderParam", gender.trim());
        }

        if (query != null && !query.isBlank()) {
            String q = "%" + query.trim() + "%";
            where.append(" AND (cs.citizen_code ILIKE :queryParam " +
                         "OR cs.first_name ILIKE :queryParam " +
                         "OR cs.last_name ILIKE :queryParam " +
                         "OR cs.nin ILIKE :queryParam " +
                         "OR COALESCE(ep.employer_name, cs.name_of_employer_business) ILIKE :queryParam " +
                         "OR COALESCE(ep.business_name, cs.name_of_employer_business) ILIKE :queryParam " +
                         "OR COALESCE(cs.tertiary_institution_name, cs.school_name) ILIKE :queryParam)");
            params.put("queryParam", q);
        }

        // Domain-specific filters
        // Education
        if (educationalLevel != null && !educationalLevel.isBlank()) {
            where.append(" AND (cs.current_educational_level ILIKE :eduParam OR cs.highest_educational_qualification ILIKE :eduParam)");
            params.put("eduParam", "%" + educationalLevel.trim() + "%");
        }

        // Health
        if (isPregnant != null) {
            where.append(" AND (COALESCE(mh.is_pregnant, cs.is_pregnant, false) = :isPregnantParam)");
            params.put("isPregnantParam", isPregnant);
        }
        if (hasHmo != null) {
            where.append(" AND (COALESCE(ep.has_hmo, cs.nhis_enrolled, false) = :hasHmoParam)");
            params.put("hasHmoParam", hasHmo);
        }
        if (bloodGroup != null && !bloodGroup.isBlank()) {
            where.append(" AND cs.blood_group = :bloodGroupParam");
            params.put("bloodGroupParam", bloodGroup.trim());
        }
        if (bloodGenotype != null && !bloodGenotype.isBlank()) {
            where.append(" AND cs.blood_genotype = :bloodGenotypeParam");
            params.put("bloodGenotypeParam", bloodGenotype.trim());
        }
        if (chronicCondition != null) {
            where.append(" AND ((COALESCE(cs.hypertension_diabetes_flag, false) = true OR " +
                         "(cs.chronic_health_registry IS NOT NULL AND TRIM(cs.chronic_health_registry) != '' AND " +
                         "LOWER(TRIM(cs.chronic_health_registry)) NOT IN ('none', 'no', 'nil', 'n/a', 'false', '0'))) = :chronicParam)");
            params.put("chronicParam", chronicCondition);
        }

        // HR & Jobs
        if (employmentTrack != null && !employmentTrack.isBlank()) {
            String track = employmentTrack.trim().toLowerCase();
            if ("employed".equals(track)) {
                where.append(" AND (COALESCE(ep.is_employed, false) = true OR cs.current_employment_status = 'employed')");
            } else if ("business".equals(track) || "doing_business".equals(track)) {
                where.append(" AND (COALESCE(ep.has_business, false) = true OR COALESCE(ep.is_cac_registered, false) = true OR cs.current_employment_status = 'business' OR cs.business_registration_number IS NOT NULL)");
            } else if ("vocational".equals(track) || "vocation".equals(track)) {
                where.append(" AND (COALESCE(ep.is_undergoing_vocational_training, false) = true)");
            } else if ("unemployed".equals(track)) {
                where.append(" AND ((COALESCE(ep.is_employed, false) = false AND COALESCE(ep.has_business, false) = false AND COALESCE(ep.is_undergoing_vocational_training, false) = false) OR cs.current_employment_status = 'unemployed')");
            }
        }
        if (cacStatus != null && !cacStatus.isBlank()) {
            if ("registered".equalsIgnoreCase(cacStatus)) {
                where.append(" AND (COALESCE(ep.is_cac_registered, false) = true OR cs.business_registration_number IS NOT NULL)");
            } else if ("unregistered".equalsIgnoreCase(cacStatus)) {
                where.append(" AND (COALESCE(ep.has_business, false) = true AND COALESCE(ep.is_cac_registered, false) = false AND cs.business_registration_number IS NULL)");
            }
        }
        if (unemployedDesiredNextStep != null && !unemployedDesiredNextStep.isBlank()) {
            where.append(" AND ep.unemployed_desired_next_step = :nextStepParam");
            params.put("nextStepParam", unemployedDesiredNextStep.trim());
        }

        // Pension
        if (pensionStatus != null && !pensionStatus.isBlank()) {
            if ("under_pension".equalsIgnoreCase(pensionStatus)) {
                where.append(" AND ((cs.cps_pension_pin IS NOT NULL AND cs.cps_pension_pin != '') OR (ep.pension_provider_name IS NOT NULL AND ep.pension_provider_name != ''))");
            } else if ("not_under_pension".equalsIgnoreCase(pensionStatus)) {
                where.append(" AND ((cs.cps_pension_pin IS NULL OR cs.cps_pension_pin = '') AND (ep.pension_provider_name IS NULL OR ep.pension_provider_name = ''))");
            }
        }
        if (isRetired != null) {
            where.append(" AND (COALESCE(ep.is_retired, (cs.age >= 60), false) = :isRetiredParam)");
            params.put("isRetiredParam", isRetired);
        }
        if (interestedInAdultCareHome != null) {
            where.append(" AND (COALESCE(ep.interested_in_adult_care_home, false) = :careHomeParam)");
            params.put("careHomeParam", interestedInAdultCareHome);
        }

        // Count query
        String countSql = "SELECT COUNT(DISTINCT cs.citizen_code) FROM analytics.citizen_summary cs " +
                "LEFT JOIN citizen_profile.adult_economic_profiles ep ON ep.citizen_code = cs.citizen_code " +
                "LEFT JOIN health.maternal_health_profiles mh ON mh.citizen_code = cs.citizen_code " +
                where.toString();
        Query countQ = em.createNativeQuery(countSql);
        params.forEach(countQ::setParameter);
        long totalElements = ((Number) countQ.getSingleResult()).longValue();

        int safeSize = Math.min(Math.max(1, size), 100);
        int safePage = Math.max(0, page);
        int offset = safePage * safeSize;

        String selectSql = "SELECT " +
                "cs.citizen_code, cs.first_name, cs.middle_name, cs.last_name, cs.phone_number, cs.email, " +
                "cs.date_of_birth, cs.age, cs.gender, cs.state_of_origin, cs.state_of_residence, cs.lga, cs.residence_lga, " +
                "cs.nin, cs.registered_at, cs.cohort_name, " +
                // Education (16-19)
                "COALESCE(cs.current_educational_level, '') AS educational_level, " +
                "COALESCE(NULLIF(cs.tertiary_institution_name, ''), cs.school_name, '') AS institution_name, " +
                "COALESCE(NULLIF(cs.current_class_grade, ''), '') AS current_class_grade, " +
                "COALESCE(cs.highest_academic_qualification, cs.highest_educational_qualification, '') AS highest_academic_qualification, " +
                // Health (20-28)
                "COALESCE(mh.is_pregnant, cs.is_pregnant, false) AS is_pregnant, " +
                "COALESCE(mh.has_started_antenatal, false) AS has_started_antenatal, " +
                "COALESCE(ep.has_hmo, cs.nhis_enrolled, false) AS has_hmo, " +
                "COALESCE(ep.hmo_provider_name, '') AS hmo_provider_name, " +
                "COALESCE(ep.hmo_policy_number, '') AS hmo_policy_number, " +
                "COALESCE(cs.blood_group, '') AS blood_group, " +
                "COALESCE(cs.blood_genotype, '') AS blood_genotype, " +
                "(COALESCE(cs.hypertension_diabetes_flag, false) = true OR " +
                "(cs.chronic_health_registry IS NOT NULL AND TRIM(cs.chronic_health_registry) != '' AND " +
                "LOWER(TRIM(cs.chronic_health_registry)) NOT IN ('none', 'no', 'nil', 'n/a', 'false', '0'))) AS chronic_condition, " +
                "COALESCE(mh.high_risk_pregnancy_flag, false) AS emergency_risk_flag, " +
                // HR & Jobs / Business (29-43)
                "COALESCE(ep.is_employed, (cs.current_employment_status = 'employed'), false) AS is_employed, " +
                "COALESCE(ep.employer_name, cs.name_of_employer_business, '') AS employer_name, " +
                "COALESCE(ep.nature_of_employment, cs.nature_of_business_job, '') AS nature_of_employment, " +
                "COALESCE(ep.has_business, (cs.current_employment_status = 'business' OR cs.business_registration_number IS NOT NULL), false) AS has_business, " +
                "COALESCE(ep.business_name, cs.name_of_employer_business, '') AS business_name, " +
                "COALESCE(ep.business_nature, cs.nature_of_business_job, '') AS business_nature, " +
                "COALESCE(ep.is_cac_registered, (cs.business_registration_number IS NOT NULL), false) AS is_cac_registered, " +
                "COALESCE(ep.cac_registration_number, cs.business_registration_number, '') AS cac_registration_number, " +
                "COALESCE(ep.is_undergoing_vocational_training, false) AS is_undergoing_vocational_training, " +
                "COALESCE(ep.vocational_trade_kind, '') AS trade_skill_kind, " +
                "COALESCE(ep.vocational_center_name, '') AS training_center_name, " +
                "COALESCE(ep.unemployed_desired_next_step, '') AS desired_next_step, " +
                "COALESCE(cs.monthly_income_range, '') AS monthly_income_range, " +
                "COALESCE(cs.industry_sector, '') AS industry_sector, " +
                // Pension (44-49)
                "COALESCE(ep.is_retired, (cs.age >= 60), false) AS is_retired, " +
                "COALESCE(ep.pension_provider_name, '') AS pension_provider_name, " +
                "COALESCE(cs.cps_pension_pin, '') AS cps_pension_pin, " +
                "COALESCE(cs.pfa_pension_balance_range, '') AS pfa_pension_balance_range, " +
                "COALESCE(cs.years_of_service, 0) AS years_of_service, " +
                "COALESCE(ep.interested_in_adult_care_home, false) AS interested_in_adult_care_home " +
                "FROM analytics.citizen_summary cs " +
                "LEFT JOIN citizen_profile.adult_economic_profiles ep ON ep.citizen_code = cs.citizen_code " +
                "LEFT JOIN health.maternal_health_profiles mh ON mh.citizen_code = cs.citizen_code " +
                where.toString() +
                " ORDER BY cs.registered_at DESC LIMIT :limit OFFSET :offset";

        Query selectQ = em.createNativeQuery(selectSql);
        params.forEach(selectQ::setParameter);
        selectQ.setParameter("limit", safeSize);
        selectQ.setParameter("offset", offset);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = selectQ.getResultList();
        List<AdminDomainCitizenListItemDto> items = new ArrayList<>();

        for (Object[] r : rows) {
            String first = safeStr(r[1]);
            String middle = safeStr(r[2]);
            String last = safeStr(r[3]);

            boolean isEmp = toBool(r[29]);
            boolean hasBiz = toBool(r[32]);
            boolean isCac = toBool(r[35]);
            boolean isVoc = toBool(r[37]);

            String track = "unemployed";
            if (isEmp) {
                track = "employed";
            } else if (hasBiz || isCac) {
                track = "business";
            } else if (isVoc) {
                track = "vocational";
            }

            String cpsPin = safeStr(r[45]);
            String pfaName = safeStr(r[44]);
            boolean isRet = toBool(r[43]);
            String disbStatus = "NOT_ENROLLED";
            if (!cpsPin.isBlank() || !pfaName.isBlank()) {
                disbStatus = isRet ? "ACTIVE" : "PENDING";
            }

            AdminDomainCitizenListItemDto item = AdminDomainCitizenListItemDto.builder()
                    .citizenCode(safeStr(r[0]))
                    .firstName(first)
                    .middleName(middle)
                    .lastName(last)
                    .phoneNumber(safeStr(r[4]))
                    .email(safeStr(r[5]))
                    .dateOfBirth(parseDate(r[6]))
                    .age(toInt(r[7]))
                    .gender(safeStr(r[8]))
                    .stateOfOrigin(safeStr(r[9]))
                    .stateOfResidence(safeStr(r[10]))
                    .lga(safeStr(r[11]))
                    .residenceLga(safeStr(r[12]))
                    .nin(safeStr(r[13]).isBlank() ? null : safeStr(r[13]))
                    .registeredAt(r[14] != null ? r[14].toString() : null)
                    .cohortName(safeStr(r[15]))
                    // Education
                    .educationalLevel(safeStr(r[16]))
                    .institutionName(safeStr(r[17]))
                    .currentClassGrade(safeStr(r[18]))
                    .highestAcademicQualification(safeStr(r[19]))
                    // Health
                    .isPregnant(toBool(r[20]))
                    .hasStartedAntenatal(toBool(r[21]))
                    .hasHmo(toBool(r[22]))
                    .hmoProviderName(safeStr(r[23]))
                    .hmoPolicyNumber(safeStr(r[24]))
                    .bloodGroup(safeStr(r[25]))
                    .bloodGenotype(safeStr(r[26]))
                    .chronicCondition(toBool(r[27]))
                    .emergencyRiskFlag(toBool(r[28]))
                    // HR & Jobs
                    .employmentTrack(track)
                    .isEmployed(isEmp)
                    .employerName(safeStr(r[30]))
                    .natureOfEmployment(safeStr(r[31]))
                    .hasBusiness(hasBiz)
                    .businessName(safeStr(r[33]))
                    .businessNature(safeStr(r[34]))
                    .isCacRegistered(isCac)
                    .cacRegistrationNumber(safeStr(r[36]))
                    .isUndergoingVocationalTraining(isVoc)
                    .tradeSkillKind(safeStr(r[38]))
                    .trainingCenterName(safeStr(r[39]))
                    .desiredNextStep(safeStr(r[40]))
                    .monthlyIncomeRange(safeStr(r[41]))
                    .industrySector(safeStr(r[42]))
                    // Pension
                    .isRetired(isRet)
                    .pensionProviderName(pfaName)
                    .cpsPensionPin(cpsPin)
                    .pfaPensionBalanceRange(safeStr(r[46]))
                    .yearsOfService(toInt(r[47]))
                    .disbursementStatus(disbStatus)
                    .interestedInAdultCareHome(toBool(r[48]))
                    .build();

            items.add(item);
        }

        return ResponseEntity.ok(PagedResult.of(items, safePage, safeSize, totalElements));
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
                "date_of_birth, gender::text, state_of_origin::text, state_of_residence::text, lga, residence_lga, address, " +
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
        builder.phoneNumber(safeStr(authRow[4]));
        builder.email(safeStr(authRow[5]));

        LocalDate dob = null;
        if (authRow[6] instanceof Date d) {
            dob = d.toLocalDate();
        } else if (authRow[6] instanceof LocalDate ld) {
            dob = ld;
        } else if (authRow[6] instanceof java.sql.Timestamp ts) {
            dob = ts.toLocalDateTime().toLocalDate();
        } else if (authRow[6] instanceof java.util.Date ud) {
            dob = new java.sql.Date(ud.getTime()).toLocalDate();
        } else if (authRow[6] != null) {
            try {
                dob = LocalDate.parse(authRow[6].toString().substring(0, 10));
            } catch (Exception ignored) {}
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
            try {
                Number count = (Number) em.createNativeQuery(
                        "SELECT COUNT(*) FROM auth.users_auth WHERE parent_nin = :nin"
                ).setParameter("nin", nin).getSingleResult();
                builder.dependentsCount(count != null ? count.intValue() : 0);
            } catch (Exception ignored) {
                builder.dependentsCount(0);
            }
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
                    "employer_address, nature_of_employment, unemployed_desired_next_step, is_retired, " +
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

                builder.desiredNextStep(safeStr(er[14]));

                // Senior Care Home & Pension
                builder.isRetired(er[15] != null ? (Boolean) er[15] : false);
                builder.pensionProviderName(safeStr(er[16]));
                builder.interestedInAdultCareHome(er[17] != null ? (Boolean) er[17] : false);

                // HMO
                builder.hasHmo(er[18] != null ? (Boolean) er[18] : false);
                builder.hmoProviderName(safeStr(er[19]));
                builder.hmoPolicyNumber(safeStr(er[20]));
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
                } else if (mr[3] instanceof java.sql.Timestamp mts) {
                    builder.estimatedDueDate(mts.toLocalDateTime().toLocalDate());
                } else if (mr[3] instanceof java.util.Date mud) {
                    builder.estimatedDueDate(new java.sql.Date(mud.getTime()).toLocalDate());
                } else if (mr[3] != null) {
                    try {
                        builder.estimatedDueDate(LocalDate.parse(mr[3].toString().substring(0, 10)));
                    } catch (Exception ignored) {}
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
                        "SELECT school_name, current_class " +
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
        resolveAdminAccessContext();
    }

    private AdminAccessContext resolveAdminAccessContext() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized. Authentication required.");
        }

        boolean isSuperAdmin = auth.getAuthorities().stream().anyMatch(a -> {
            String role = a.getAuthority();
            return "super_admin".equalsIgnoreCase(role) ||
                   "ROLE_super_admin".equalsIgnoreCase(role);
        });

        boolean isAgencyAdmin = auth.getAuthorities().stream().anyMatch(a -> {
            String role = a.getAuthority();
            return "agency_admin".equalsIgnoreCase(role) ||
                   "ROLE_agency_admin".equalsIgnoreCase(role);
        });

        if (!isSuperAdmin && !isAgencyAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Access denied. Requires agency_admin or super_admin role.");
        }

        String stateResidence = null;
        if (!isSuperAdmin) {
            String adminCode = auth.getName();
            try {
                @SuppressWarnings("unchecked")
                List<Object[]> rows = em.createNativeQuery(
                        "SELECT state_of_residence::text FROM auth.admin_user WHERE citizen_code = :code"
                ).setParameter("code", adminCode).getResultList();
                if (!rows.isEmpty() && rows.get(0) != null) {
                    stateResidence = safeStr(rows.get(0));
                }
            } catch (Exception ignored) {}
        }

        return new AdminAccessContext(isSuperAdmin, stateResidence);
    }

    private boolean toBool(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean b) return b;
        if (obj instanceof Number n) return n.intValue() == 1;
        String s = obj.toString().trim().toLowerCase();
        return "true".equals(s) || "t".equals(s) || "1".equals(s);
    }

    private Integer toInt(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(obj.toString().trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDate parseDate(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Date d) return d.toLocalDate();
        if (obj instanceof LocalDate ld) return ld;
        if (obj instanceof java.sql.Timestamp ts) return ts.toLocalDateTime().toLocalDate();
        if (obj instanceof java.util.Date ud) return new java.sql.Date(ud.getTime()).toLocalDate();
        try {
            return LocalDate.parse(obj.toString().substring(0, 10));
        } catch (Exception ignored) {
            return null;
        }
    }

    private String safeStr(Object obj) {
        return obj != null ? obj.toString().trim() : "";
    }
}

