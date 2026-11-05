package com.goldbyte.citieye_server.userauth.internal.service;

import com.goldbyte.citieye_server.userauth.FetchUserAuthoritiesEvent;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenDependentDto;
import com.goldbyte.citieye_server.userauth.internal.dto.CitizenLifecycleStatusDto;
import com.goldbyte.citieye_server.userauth.internal.model.CitizenAuthEntity;
import com.goldbyte.citieye_server.userauth.internal.model.enums.CitizenCohortType;
import com.goldbyte.citieye_server.userauth.internal.model.enums.GenderType;
import com.goldbyte.citieye_server.userauth.internal.repo.CitizenRegRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Centralized service implementing DRY lifecycle logic, age calculations,
 * age-partitioning validation, parent-dependent 1:N mapping, and adult NIN upgrades.
 */
@Service
public class CitizenLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(CitizenLifecycleService.class);

    @Autowired
    private CitizenRegRepo citizenRegRepo;

    @Autowired
    @Lazy
    private JwtTokenService jwtTokenService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    /**
     * Calculates chronological age based on date of birth relative to current server date.
     */
    public int calculateAge(LocalDate dateOfBirth) {
        if (dateOfBirth == null) {
            return 0;
        }
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    /**
     * Resolves the citizen cohort type based on age and gender.
     */
    public CitizenCohortType resolveCohortType(LocalDate dateOfBirth, GenderType gender) {
        int age = calculateAge(dateOfBirth);
        if (age < 16) {
            return CitizenCohortType.MINOR;
        } else if (age < 18) {
            return CitizenCohortType.TRANSITIONING_ADULT;
        } else {
            return (gender == GenderType.female) ? CitizenCohortType.ADULT_FEMALE : CitizenCohortType.ADULT_MALE;
        }
    }

    public boolean isMinor(LocalDate dateOfBirth) {
        return calculateAge(dateOfBirth) < 16;
    }

    public boolean isInGracePeriod(LocalDate dateOfBirth) {
        int age = calculateAge(dateOfBirth);
        return age >= 16 && age < 18;
    }

    public boolean isAdult(LocalDate dateOfBirth) {
        return calculateAge(dateOfBirth) >= 18;
    }

    /**
     * Validates registration business rules based on citizen age:
     * - Age < 16: Parent NIN strictly required; 1:N allowed; personal NIN optional.
     * - Age 16 - 17: Either personal NIN or parent NIN permitted under 2-year grace period.
     * - Age >= 18: Personal NIN strictly required and must be unique.
     */
    public void validateRegistrationAgeRules(LocalDate dateOfBirth, String nin, String parentNin) {
        if (dateOfBirth == null) {
            throw new IllegalArgumentException("Date of birth is required");
        }
        if (dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth cannot be in the future");
        }

        int age = calculateAge(dateOfBirth);
        String trimmedNin = (nin != null && !nin.isBlank()) ? nin.trim() : null;
        String trimmedParentNin = (parentNin != null && !parentNin.isBlank()) ? parentNin.trim() : null;

        if (age < 16) {
            // Minor account validation
            if (trimmedParentNin == null) {
                throw new IllegalArgumentException("Parent/Guardian NIN is required for minors under 16 years of age");
            }
            if (!trimmedParentNin.matches("^\\d{11}$")) {
                throw new IllegalArgumentException("Parent/Guardian NIN must be exactly 11 numeric digits");
            }

            // Optional personal NIN check for minors
            if (trimmedNin != null) {
                if (!trimmedNin.matches("^\\d{11}$")) {
                    throw new IllegalArgumentException("NIN must be exactly 11 numeric digits");
                }
                Optional<CitizenAuthEntity> existing = citizenRegRepo.findFirstByNin(trimmedNin);
                if (existing.isPresent()) {
                    throw new IllegalArgumentException("NIN already registered to another citizen");
                }
            }
        } else if (age < 18) {
            // 16-17 Transitioning youth (2-year grace period)
            if (trimmedNin != null) {
                if (!trimmedNin.matches("^\\d{11}$")) {
                    throw new IllegalArgumentException("NIN must be exactly 11 numeric digits");
                }
                Optional<CitizenAuthEntity> existing = citizenRegRepo.findFirstByNin(trimmedNin);
                if (existing.isPresent()) {
                    throw new IllegalArgumentException("NIN already registered to another citizen");
                }
            } else if (trimmedParentNin != null) {
                if (!trimmedParentNin.matches("^\\d{11}$")) {
                    throw new IllegalArgumentException("Parent/Guardian NIN must be exactly 11 numeric digits");
                }
            }
        } else {
            // Adult (>= 18) account validation
            if (trimmedNin == null) {
                throw new IllegalArgumentException("National Identification Number (NIN) is required for adult registration");
            }
            if (!trimmedNin.matches("^\\d{11}$")) {
                throw new IllegalArgumentException("NIN must be exactly 11 numeric digits");
            }
            Optional<CitizenAuthEntity> existing = citizenRegRepo.findFirstByNin(trimmedNin);
            if (existing.isPresent()) {
                throw new IllegalArgumentException("NIN already registered to another citizen");
            }
        }
    }

    /**
     * Retrieves all minor dependents registered under the authenticated parent's NIN.
     */
    @Transactional(readOnly = true)
    public List<CitizenDependentDto> getDependents(String parentCitizenCode) {
        CitizenAuthEntity parent = citizenRegRepo.findFirstByCitizenCode(parentCitizenCode)
                .orElseThrow(() -> new IllegalArgumentException("Parent citizen account not found"));

        String parentNin = parent.getNin();
        if (parentNin == null || parentNin.isBlank()) {
            return Collections.emptyList();
        }

        List<CitizenAuthEntity> dependents = citizenRegRepo.findAllByParentNin(parentNin.trim());
        List<CitizenDependentDto> dtos = new ArrayList<>();

        for (CitizenAuthEntity dep : dependents) {
            dtos.add(CitizenDependentDto.builder()
                    .citizenCode(dep.getCitizenCode())
                    .firstName(dep.getFirstName())
                    .middleName(dep.getMiddleName())
                    .lastName(dep.getLastName())
                    .dateOfBirth(dep.getDateOfBirth())
                    .age(calculateAge(dep.getDateOfBirth()))
                    .gender(dep.getGender() != null ? dep.getGender().name() : null)
                    .parentNin(dep.getParentNin())
                    .build());
        }

        return dtos;
    }

    /**
     * Upgrades a citizen's account with their personal Adult NIN upon reaching age 16+.
     * Generates and returns a refreshed token containing updated claims.
     */
    @Transactional
    public String upgradeAdultNin(String citizenCode, String newNin) {
        if (newNin == null || !newNin.trim().matches("^\\d{11}$")) {
            throw new IllegalArgumentException("NIN must be exactly 11 numeric digits");
        }
        String cleanNin = newNin.trim();

        CitizenAuthEntity citizen = citizenRegRepo.findFirstByCitizenCode(citizenCode)
                .orElseThrow(() -> new IllegalArgumentException("Citizen account not found: " + citizenCode));

        int age = calculateAge(citizen.getDateOfBirth());
        if (age < 16) {
            throw new IllegalArgumentException("Citizen must be at least 16 years of age to upgrade to an adult NIN");
        }

        Optional<CitizenAuthEntity> existing = citizenRegRepo.findFirstByNinAndCitizenCodeNot(cleanNin, citizenCode);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("NIN already registered to another citizen account");
        }

        citizen.setNin(cleanNin);
        citizenRegRepo.save(citizen);

        log.info("Citizen '{}' successfully upgraded to adult NIN '{}'", citizenCode, cleanNin);

        // Fetch authorities to issue refreshed JWT
        FetchUserAuthoritiesEvent authorityEvent = new FetchUserAuthoritiesEvent(
                citizen.getRole().name(), citizen.getCitizenCode());
        eventPublisher.publishEvent(authorityEvent);

        List<String> tokenAuthorities = new ArrayList<>();
        if (citizen.getRole() != null) {
            tokenAuthorities.add(citizen.getRole().name());
        }
        if (authorityEvent.getAuthorities() != null) {
            tokenAuthorities.addAll(authorityEvent.getAuthorities());
        }

        return jwtTokenService.generateCitizenToken(citizen, tokenAuthorities);
    }

    /**
     * Resolves a lightweight snapshot of the citizen's demographic lifecycle status.
     */
    @Transactional(readOnly = true)
    public CitizenLifecycleStatusDto getLifecycleStatus(String citizenCode) {
        CitizenAuthEntity citizen = citizenRegRepo.findFirstByCitizenCode(citizenCode)
                .orElseThrow(() -> new IllegalArgumentException("Citizen account not found: " + citizenCode));

        LocalDate dob = citizen.getDateOfBirth();
        int age = calculateAge(dob);
        boolean isMinor = age < 16;
        boolean inGrace = age >= 16 && age < 18;
        boolean isAdult = age >= 18;
        boolean hasNin = citizen.getNin() != null && !citizen.getNin().isBlank();

        int dependentsCount = 0;
        if (hasNin) {
            dependentsCount = (int) citizenRegRepo.countByParentNin(citizen.getNin().trim());
        }

        CitizenCohortType cohort = resolveCohortType(dob, citizen.getGender());

        boolean isNinRequired;
        boolean canUpdateAdultProfile;
        String transitionMessage;

        if (isMinor) {
            isNinRequired = false;
            canUpdateAdultProfile = false;
            transitionMessage = "Minor dependent account (linked to parent/guardian NIN)";
        } else if (inGrace) {
            isNinRequired = false;
            canUpdateAdultProfile = true;
            transitionMessage = hasNin
                    ? "Transitioning adult (Adult NIN provided)"
                    : "Age-16 Milestone: You have reached 16 years of age. Please provide your 11-digit Adult NIN. You have a 2-year grace period until age 18 to complete your adult identity registration.";
        } else {
            isNinRequired = !hasNin;
            canUpdateAdultProfile = hasNin;
            transitionMessage = hasNin
                    ? "Adult citizen profile active"
                    : "Adult Action Required: You are 18 or older. Providing your individual 11-digit Adult NIN is mandatory to update your adult profile, tertiary education, and economic records. Please upgrade your NIN at /api/citizen/nin-upgrade.";
        }

        return CitizenLifecycleStatusDto.builder()
                .citizenCode(citizen.getCitizenCode())
                .age(age)
                .dateOfBirth(dob)
                .gender(citizen.getGender() != null ? citizen.getGender().name() : null)
                .cohort(cohort.name())
                .isMinor(isMinor)
                .isInGracePeriod(inGrace)
                .isAdult(isAdult)
                .hasNin(hasNin)
                .isNinRequired(isNinRequired)
                .canUpdateAdultProfile(canUpdateAdultProfile)
                .nin(citizen.getNin())
                .parentNin(citizen.getParentNin())
                .dependentsCount(dependentsCount)
                .transitionMessage(transitionMessage)
                .message("Lifecycle status resolved successfully")
                .build();
    }

    /**
     * Checks if caller is authorized to view or manage a minor child's records.
     * Permitted if caller is the child themselves, or if caller is the parent whose NIN matches
     * the child's parent NIN, or if caller has staff/admin privileges.
     */
    @Transactional(readOnly = true)
    public boolean isAuthorizedForChild(String callerCode, String childCode, org.springframework.security.core.Authentication auth) {
        if (callerCode == null || childCode == null) {
            return false;
        }
        if (callerCode.trim().equalsIgnoreCase(childCode.trim())) {
            return true;
        }

        // Staff or admin override
        if (auth != null && auth.getAuthorities() != null) {
            boolean isStaff = auth.getAuthorities().stream().anyMatch(a -> {
                String role = a.getAuthority();
                return "field_officer_education".equalsIgnoreCase(role) ||
                       "ROLE_field_officer_education".equalsIgnoreCase(role) ||
                       "field_officer_health".equalsIgnoreCase(role) ||
                       "ROLE_field_officer_health".equalsIgnoreCase(role) ||
                       "field_officer".equalsIgnoreCase(role) ||
                       "ROLE_field_officer".equalsIgnoreCase(role) ||
                       "agency_admin".equalsIgnoreCase(role) ||
                       "ROLE_agency_admin".equalsIgnoreCase(role) ||
                       "super_admin".equalsIgnoreCase(role) ||
                       "ROLE_super_admin".equalsIgnoreCase(role);
            });
            if (isStaff) {
                return true;
            }
        }

        // Parent-dependent validation via Parent NIN
        CitizenAuthEntity parent = citizenRegRepo.findFirstByCitizenCode(callerCode.trim()).orElse(null);
        CitizenAuthEntity child = citizenRegRepo.findFirstByCitizenCode(childCode.trim()).orElse(null);
        if (parent != null && child != null && parent.getNin() != null && child.getParentNin() != null) {
            return parent.getNin().trim().equalsIgnoreCase(child.getParentNin().trim());
        }

        return false;
    }
}

