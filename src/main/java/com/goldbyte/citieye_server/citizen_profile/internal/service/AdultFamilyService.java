package com.goldbyte.citieye_server.citizen_profile.internal.service;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.AdultFamilyProfileDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.SaveAdultFamilyProfileRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultFamilyProfile;
import com.goldbyte.citieye_server.citizen_profile.internal.model.Profile;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.AdultFamilyProfileRepository;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.ProfileRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Service managing adult marital status and household demographics,
 * accommodating monogamous and customary/Islamic polygamous structures.
 */
@Service
public class AdultFamilyService {

    private static final Logger log = LoggerFactory.getLogger(AdultFamilyService.class);

    public static final Set<String> ALLOWED_MARITAL_STATUSES = Set.of(
            "SINGLE", "MARRIED", "DIVORCED", "WIDOWED"
    );

    private final AdultFamilyProfileRepository familyProfileRepository;
    private final ProfileRepository profileRepository;
    private final UserAuthPublicService userAuthPublicService;

    public AdultFamilyService(
            AdultFamilyProfileRepository familyProfileRepository,
            ProfileRepository profileRepository,
            UserAuthPublicService userAuthPublicService) {
        this.familyProfileRepository = familyProfileRepository;
        this.profileRepository = profileRepository;
        this.userAuthPublicService = userAuthPublicService;
    }

    /**
     * Saves or updates adult marital status and family demographics.
     */
    @Transactional
    public AdultFamilyProfileDto saveOrUpdateProfile(String citizenCode, SaveAdultFamilyProfileRequest request) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Family profile request payload is required.");
        }

        String cleanCode = citizenCode.trim();

        // 1. Resolve age/DOB and verify adult eligibility (>= 16)
        Optional<LocalDate> dobOpt = userAuthPublicService.getCitizenDateOfBirth(cleanCode);
        if (dobOpt.isPresent()) {
            int age = Period.between(dobOpt.get(), LocalDate.now()).getYears();
            if (age < 16) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Family and marital profile is restricted to adult citizens (16 years or older).");
            }
        }

        // 2. Validate adult NIN compliance (hard gate at age 18)
        if (userAuthPublicService != null && !userAuthPublicService.isAdultNinCompliant(cleanCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "NIN required: Citizens aged 18 and older must register their individual 11-digit Adult NIN to update adult records. Please upgrade your NIN at /api/citizen/nin-upgrade.");
        }

        // 3. Resolve gender
        String gender = userAuthPublicService.getCitizenGender(cleanCode)
                .map(g -> g.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Citizen profile or gender not found for citizen code: " + cleanCode));

        // 3. Validate marital status
        if (request.getMaritalStatus() == null || request.getMaritalStatus().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Marital status is required.");
        }
        String maritalStatus = request.getMaritalStatus().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_MARITAL_STATUSES.contains(maritalStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid marital status. Allowed values: " + ALLOWED_MARITAL_STATUSES);
        }

        // 4. Validate gender-specific marital and household rules
        Integer numberOfWives = null;
        boolean isMale = "MALE".equalsIgnoreCase(gender);
        boolean isFemale = "FEMALE".equalsIgnoreCase(gender);

        if (isMale) {
            if ("MARRIED".equalsIgnoreCase(maritalStatus)) {
                if (request.getNumberOfWives() == null || request.getNumberOfWives() < 1) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Married male citizens must specify the number of wives (minimum 1).");
                }
                numberOfWives = request.getNumberOfWives();
            } else {
                if (request.getNumberOfWives() != null && request.getNumberOfWives() > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Number of wives is only applicable to married male citizens.");
                }
            }
        } else if (isFemale) {
            if (request.getNumberOfWives() != null && request.getNumberOfWives() > 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Number of wives is not applicable for female citizens.");
            }
        }

        // 5. Children tracking rules (DRY: applies consistently)
        boolean hasChildren = Boolean.TRUE.equals(request.getHasChildren());
        int numberOfChildren = request.getNumberOfChildren() != null ? request.getNumberOfChildren() : 0;

        if (hasChildren && numberOfChildren < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Number of children must be at least 1 when hasChildren is true.");
        }
        if (!hasChildren && numberOfChildren > 0) {
            hasChildren = true;
        }

        // 6. Find or create entity
        AdultFamilyProfile profile = familyProfileRepository.findByCitizenCode(cleanCode)
                .orElseGet(() -> {
                    AdultFamilyProfile p = new AdultFamilyProfile();
                    p.setCitizenCode(cleanCode);
                    p.setCreatedAt(OffsetDateTime.now());
                    return p;
                });

        profile.setGender(gender);
        profile.setMaritalStatus(maritalStatus);
        profile.setNumberOfWives(numberOfWives);
        profile.setHasChildren(hasChildren);
        profile.setNumberOfChildren(numberOfChildren);
        profile.setUpdatedAt(OffsetDateTime.now());

        AdultFamilyProfile saved = familyProfileRepository.save(profile);

        // 7. Legacy profile synchronization
        syncLegacyProfile(cleanCode, maritalStatus, numberOfChildren);

        return mapToDto(saved);
    }

    /**
     * Retrieves adult family profile for the given citizen.
     */
    @Transactional(readOnly = true)
    public AdultFamilyProfileDto getProfile(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        String cleanCode = citizenCode.trim();
        return familyProfileRepository.findByCitizenCode(cleanCode)
                .map(this::mapToDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Adult family profile not found for citizen code: " + cleanCode));
    }

    private void syncLegacyProfile(String citizenCode, String maritalStatus, int childrenCount) {
        try {
            Optional<Profile> legacyProfileOpt = profileRepository.findById(citizenCode);
            if (legacyProfileOpt.isPresent()) {
                Profile lp = legacyProfileOpt.get();
                lp.setMaritalStatus(maritalStatus);
                lp.setDependentChildrenCount(childrenCount);
                lp.setUpdatedAt(OffsetDateTime.now());
                profileRepository.save(lp);
            }
        } catch (Exception e) {
            log.warn("Could not sync legacy profile for citizen {}: {}", citizenCode, e.getMessage());
        }
    }

    private AdultFamilyProfileDto mapToDto(AdultFamilyProfile p) {
        return AdultFamilyProfileDto.builder()
                .id(p.getId())
                .citizenCode(p.getCitizenCode())
                .gender(p.getGender())
                .maritalStatus(p.getMaritalStatus())
                .numberOfWives(p.getNumberOfWives())
                .hasChildren(p.getHasChildren())
                .numberOfChildren(p.getNumberOfChildren())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}

