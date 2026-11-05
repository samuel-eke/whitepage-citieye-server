package com.goldbyte.citieye_server.citizen_profile.internal.service;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.*;
import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultEconomicProfile;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.AdultEconomicProfileRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Set;

/**
 * Service managing adult multi-track economic, enterprise, employment,
 * retirement, and medical HMO profiles.
 */
@Service
public class AdultEconomicService {

    private static final Logger log = LoggerFactory.getLogger(AdultEconomicService.class);

    private static final Set<String> ALLOWED_EMPLOYMENT_NATURES = Set.of(
            "FULL_TIME", "PART_TIME", "CONTRACT", "GIG_FREELANCE"
    );

    private static final Set<String> ALLOWED_UNEMPLOYMENT_NEXT_STEPS = Set.of(
            "SEARCH_FOR_JOBS", "FUNDS_FOR_BUSINESS", "CONTINUE_WITH_SCHOOL",
            "VOCATIONAL_SKILL_ACQUISITION", "OTHER"
    );

    private final AdultEconomicProfileRepository repository;
    private final UserAuthPublicService userAuthPublicService;

    public AdultEconomicService(
            AdultEconomicProfileRepository repository,
            UserAuthPublicService userAuthPublicService) {
        this.repository = repository;
        this.userAuthPublicService = userAuthPublicService;
    }

    /**
     * Saves or replaces a citizen's adult economic profile.
     */
    @Transactional
    public AdultEconomicProfileDto saveOrUpdateProfile(String citizenCode, SaveAdultEconomicProfileRequest req) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (req == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Economic profile payload is required.");
        }

        String cleanCode = citizenCode.trim();
        validateAdultNinCompliance(cleanCode);
        validateEconomicPayload(req);

        AdultEconomicProfile profile = repository.findByCitizenCode(cleanCode)
                .orElseGet(() -> {
                    AdultEconomicProfile p = new AdultEconomicProfile();
                    p.setCitizenCode(citizenCode.trim());
                    p.setCreatedAt(OffsetDateTime.now());
                    return p;
                });

        // Track A: Vocational
        profile.setIsUndergoingVocationalTraining(Boolean.TRUE.equals(req.getIsUndergoingVocationalTraining()));
        profile.setVocationalTradeKind(req.getVocationalTradeKind() != null ? req.getVocationalTradeKind().trim() : null);
        profile.setVocationalCenterName(req.getVocationalCenterName() != null ? req.getVocationalCenterName().trim() : null);
        profile.setVocationalCenterLocation(req.getVocationalCenterLocation() != null ? req.getVocationalCenterLocation().trim() : null);
        profile.setVocationalDurationMonths(req.getVocationalDurationMonths());

        // Track B: Business
        profile.setHasBusiness(Boolean.TRUE.equals(req.getHasBusiness()));
        profile.setBusinessName(req.getBusinessName() != null ? req.getBusinessName().trim() : null);
        profile.setBusinessNature(req.getBusinessNature() != null ? req.getBusinessNature().trim() : null);
        profile.setIsCacRegistered(Boolean.TRUE.equals(req.getIsCacRegistered()));
        profile.setCacRegistrationNumber(req.getCacRegistrationNumber() != null ? req.getCacRegistrationNumber().trim() : null);

        // Track C: Employment
        profile.setIsEmployed(Boolean.TRUE.equals(req.getIsEmployed()));
        profile.setEmployerName(req.getEmployerName() != null ? req.getEmployerName().trim() : null);
        profile.setEmployerAddress(req.getEmployerAddress() != null ? req.getEmployerAddress().trim() : null);
        profile.setNatureOfEmployment(req.getNatureOfEmployment() != null ? req.getNatureOfEmployment().trim().toUpperCase() : null);

        // Track D: Unemployment
        profile.setIsUnemployed(Boolean.TRUE.equals(req.getIsUnemployed()));
        profile.setUnemployedDesiredNextStep(req.getUnemployedDesiredNextStep() != null ? req.getUnemployedDesiredNextStep().trim().toUpperCase() : null);
        profile.setOtherInterventionDetails(req.getOtherInterventionDetails() != null ? req.getOtherInterventionDetails().trim() : null);

        // Track E: Retirement & Elder Care
        profile.setIsRetired(Boolean.TRUE.equals(req.getIsRetired()));
        profile.setPensionProviderName(req.getPensionProviderName() != null ? req.getPensionProviderName().trim() : null);
        profile.setInterestedInAdultCareHome(Boolean.TRUE.equals(req.getInterestedInAdultCareHome()));

        // Track F: HMO Coverage
        profile.setHasHmo(Boolean.TRUE.equals(req.getHasHmo()));
        profile.setHmoProviderName(req.getHmoProviderName() != null ? req.getHmoProviderName().trim() : null);
        profile.setHmoPolicyNumber(req.getHmoPolicyNumber() != null ? req.getHmoPolicyNumber().trim() : null);

        profile.setUpdatedAt(OffsetDateTime.now());

        AdultEconomicProfile saved = repository.save(profile);
        log.info("Saved adult economic profile for citizen '{}'", citizenCode);

        return mapToDto(saved);
    }

    /**
     * Retrieves an adult citizen's economic profile, or returns an unpopulated template if none exists.
     */
    @Transactional(readOnly = true)
    public AdultEconomicProfileDto getProfile(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        return repository.findByCitizenCode(citizenCode.trim())
                .map(this::mapToDto)
                .orElseGet(() -> AdultEconomicProfileDto.builder()
                        .citizenCode(citizenCode.trim())
                        .isUndergoingVocationalTraining(false)
                        .hasBusiness(false)
                        .isCacRegistered(false)
                        .isEmployed(false)
                        .isUnemployed(false)
                        .isRetired(false)
                        .interestedInAdultCareHome(false)
                        .hasHmo(false)
                        .build());
    }

    @Transactional
    public AdultEconomicProfileDto updateVocationalTrack(String citizenCode, UpdateVocationalTrackRequest req) {
        AdultEconomicProfile profile = getOrCreateEntity(citizenCode);
        boolean active = Boolean.TRUE.equals(req.getIsUndergoingVocationalTraining());
        profile.setIsUndergoingVocationalTraining(active);

        if (active) {
            if (req.getVocationalTradeKind() == null || req.getVocationalTradeKind().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vocational trade kind is required when active.");
            }
            if (req.getVocationalCenterName() == null || req.getVocationalCenterName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Training center name is required when active.");
            }
            if (req.getVocationalCenterLocation() == null || req.getVocationalCenterLocation().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Training center location is required when active.");
            }
            if (req.getVocationalDurationMonths() == null || req.getVocationalDurationMonths() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Training duration in months must be greater than zero.");
            }

            profile.setVocationalTradeKind(req.getVocationalTradeKind().trim());
            profile.setVocationalCenterName(req.getVocationalCenterName().trim());
            profile.setVocationalCenterLocation(req.getVocationalCenterLocation().trim());
            profile.setVocationalDurationMonths(req.getVocationalDurationMonths());
        }

        profile.setUpdatedAt(OffsetDateTime.now());
        return mapToDto(repository.save(profile));
    }

    @Transactional
    public AdultEconomicProfileDto updateBusinessTrack(String citizenCode, UpdateBusinessTrackRequest req) {
        AdultEconomicProfile profile = getOrCreateEntity(citizenCode);
        boolean hasBiz = Boolean.TRUE.equals(req.getHasBusiness());
        profile.setHasBusiness(hasBiz);

        if (hasBiz) {
            if (req.getBusinessName() == null || req.getBusinessName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Business name is required when hasBusiness is true.");
            }
            if (req.getBusinessNature() == null || req.getBusinessNature().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nature of business is required when hasBusiness is true.");
            }

            profile.setBusinessName(req.getBusinessName().trim());
            profile.setBusinessNature(req.getBusinessNature().trim());
            boolean cac = Boolean.TRUE.equals(req.getIsCacRegistered());
            profile.setIsCacRegistered(cac);

            if (cac) {
                if (req.getCacRegistrationNumber() == null || req.getCacRegistrationNumber().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CAC registration number is required when business is registered.");
                }
                profile.setCacRegistrationNumber(req.getCacRegistrationNumber().trim());
            } else {
                profile.setCacRegistrationNumber(null);
            }
        }

        profile.setUpdatedAt(OffsetDateTime.now());
        return mapToDto(repository.save(profile));
    }

    @Transactional
    public AdultEconomicProfileDto updateEmploymentTrack(String citizenCode, UpdateEmploymentTrackRequest req) {
        AdultEconomicProfile profile = getOrCreateEntity(citizenCode);

        if (req.getIsEmployed() != null) {
            boolean emp = req.getIsEmployed();
            profile.setIsEmployed(emp);
            if (emp) {
                if (req.getEmployerName() == null || req.getEmployerName().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employer name is required when employed.");
                }
                if (req.getEmployerAddress() == null || req.getEmployerAddress().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employer address is required when employed.");
                }
                if (req.getNatureOfEmployment() == null || !ALLOWED_EMPLOYMENT_NATURES.contains(req.getNatureOfEmployment().trim().toUpperCase())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid nature of employment is required: " + ALLOWED_EMPLOYMENT_NATURES);
                }

                profile.setEmployerName(req.getEmployerName().trim());
                profile.setEmployerAddress(req.getEmployerAddress().trim());
                profile.setNatureOfEmployment(req.getNatureOfEmployment().trim().toUpperCase());
            }
        }

        if (req.getIsUnemployed() != null) {
            boolean unemp = req.getIsUnemployed();
            profile.setIsUnemployed(unemp);
            if (unemp) {
                if (req.getUnemployedDesiredNextStep() == null || !ALLOWED_UNEMPLOYMENT_NEXT_STEPS.contains(req.getUnemployedDesiredNextStep().trim().toUpperCase())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid desired next step is required: " + ALLOWED_UNEMPLOYMENT_NEXT_STEPS);
                }
                profile.setUnemployedDesiredNextStep(req.getUnemployedDesiredNextStep().trim().toUpperCase());
                if ("OTHER".equalsIgnoreCase(profile.getUnemployedDesiredNextStep())) {
                    if (req.getOtherInterventionDetails() == null || req.getOtherInterventionDetails().isBlank()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Other intervention details must be described.");
                    }
                    profile.setOtherInterventionDetails(req.getOtherInterventionDetails().trim());
                } else {
                    profile.setOtherInterventionDetails(req.getOtherInterventionDetails());
                }
            }
        }

        profile.setUpdatedAt(OffsetDateTime.now());
        return mapToDto(repository.save(profile));
    }

    @Transactional
    public AdultEconomicProfileDto updateRetirementTrack(String citizenCode, UpdateRetirementTrackRequest req) {
        AdultEconomicProfile profile = getOrCreateEntity(citizenCode);
        boolean retired = Boolean.TRUE.equals(req.getIsRetired());
        profile.setIsRetired(retired);

        if (retired) {
            if (req.getPensionProviderName() == null || req.getPensionProviderName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pension provider name (PFA) is required when retired.");
            }
            profile.setPensionProviderName(req.getPensionProviderName().trim());
        }

        if (req.getInterestedInAdultCareHome() != null) {
            profile.setInterestedInAdultCareHome(req.getInterestedInAdultCareHome());
        }

        profile.setUpdatedAt(OffsetDateTime.now());
        return mapToDto(repository.save(profile));
    }

    @Transactional
    public AdultEconomicProfileDto updateHmoTrack(String citizenCode, UpdateHmoTrackRequest req) {
        AdultEconomicProfile profile = getOrCreateEntity(citizenCode);
        boolean hmo = Boolean.TRUE.equals(req.getHasHmo());
        profile.setHasHmo(hmo);

        if (hmo) {
            if (req.getHmoProviderName() == null || req.getHmoProviderName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "HMO provider name is required when hasHmo is true.");
            }
            profile.setHmoProviderName(req.getHmoProviderName().trim());
            profile.setHmoPolicyNumber(req.getHmoPolicyNumber() != null ? req.getHmoPolicyNumber().trim() : null);
        } else {
            profile.setHmoProviderName(null);
            profile.setHmoPolicyNumber(null);
        }

        profile.setUpdatedAt(OffsetDateTime.now());
        return mapToDto(repository.save(profile));
    }

    private AdultEconomicProfile getOrCreateEntity(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        String cleanCode = citizenCode.trim();
        validateAdultNinCompliance(cleanCode);
        return repository.findByCitizenCode(cleanCode)
                .orElseGet(() -> {
                    AdultEconomicProfile p = new AdultEconomicProfile();
                    p.setCitizenCode(cleanCode);
                    p.setCreatedAt(OffsetDateTime.now());
                    return p;
                });
    }

    private void validateAdultNinCompliance(String cleanCode) {
        if (userAuthPublicService != null && !userAuthPublicService.isAdultNinCompliant(cleanCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "NIN required: Citizens aged 18 and older must register their individual 11-digit Adult NIN to update adult records. Please upgrade your NIN at /api/citizen/nin-upgrade.");
        }
    }

    private void validateEconomicPayload(SaveAdultEconomicProfileRequest req) {
        if (Boolean.TRUE.equals(req.getIsUndergoingVocationalTraining())) {
            if (req.getVocationalTradeKind() == null || req.getVocationalTradeKind().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vocational trade kind is required.");
            }
            if (req.getVocationalCenterName() == null || req.getVocationalCenterName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vocational center name is required.");
            }
            if (req.getVocationalCenterLocation() == null || req.getVocationalCenterLocation().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vocational center location is required.");
            }
            if (req.getVocationalDurationMonths() == null || req.getVocationalDurationMonths() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vocational duration in months must be greater than zero.");
            }
        }

        if (Boolean.TRUE.equals(req.getHasBusiness())) {
            if (req.getBusinessName() == null || req.getBusinessName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Business name is required.");
            }
            if (req.getBusinessNature() == null || req.getBusinessNature().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Business nature is required.");
            }
            if (Boolean.TRUE.equals(req.getIsCacRegistered())) {
                if (req.getCacRegistrationNumber() == null || req.getCacRegistrationNumber().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CAC registration number is required when business is registered.");
                }
            }
        }

        if (Boolean.TRUE.equals(req.getIsEmployed())) {
            if (req.getEmployerName() == null || req.getEmployerName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employer name is required.");
            }
            if (req.getEmployerAddress() == null || req.getEmployerAddress().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employer address is required.");
            }
            if (req.getNatureOfEmployment() == null || !ALLOWED_EMPLOYMENT_NATURES.contains(req.getNatureOfEmployment().trim().toUpperCase())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid nature of employment is required: " + ALLOWED_EMPLOYMENT_NATURES);
            }
        }

        if (Boolean.TRUE.equals(req.getIsUnemployed())) {
            if (req.getUnemployedDesiredNextStep() == null || !ALLOWED_UNEMPLOYMENT_NEXT_STEPS.contains(req.getUnemployedDesiredNextStep().trim().toUpperCase())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid desired next step is required: " + ALLOWED_UNEMPLOYMENT_NEXT_STEPS);
            }
            if ("OTHER".equalsIgnoreCase(req.getUnemployedDesiredNextStep())) {
                if (req.getOtherInterventionDetails() == null || req.getOtherInterventionDetails().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Other intervention details must be described.");
                }
            }
        }

        if (Boolean.TRUE.equals(req.getIsRetired())) {
            if (req.getPensionProviderName() == null || req.getPensionProviderName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pension provider name is required when retired.");
            }
        }

        if (Boolean.TRUE.equals(req.getHasHmo())) {
            if (req.getHmoProviderName() == null || req.getHmoProviderName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "HMO provider name is required when hasHmo is true.");
            }
        }
    }

    private AdultEconomicProfileDto mapToDto(AdultEconomicProfile p) {
        return AdultEconomicProfileDto.builder()
                .id(p.getId())
                .citizenCode(p.getCitizenCode())
                .isUndergoingVocationalTraining(p.getIsUndergoingVocationalTraining())
                .vocationalTradeKind(p.getVocationalTradeKind())
                .vocationalCenterName(p.getVocationalCenterName())
                .vocationalCenterLocation(p.getVocationalCenterLocation())
                .vocationalDurationMonths(p.getVocationalDurationMonths())
                .hasBusiness(p.getHasBusiness())
                .businessName(p.getBusinessName())
                .businessNature(p.getBusinessNature())
                .isCacRegistered(p.getIsCacRegistered())
                .cacRegistrationNumber(p.getCacRegistrationNumber())
                .isEmployed(p.getIsEmployed())
                .employerName(p.getEmployerName())
                .employerAddress(p.getEmployerAddress())
                .natureOfEmployment(p.getNatureOfEmployment())
                .isUnemployed(p.getIsUnemployed())
                .unemployedDesiredNextStep(p.getUnemployedDesiredNextStep())
                .otherInterventionDetails(p.getOtherInterventionDetails())
                .isRetired(p.getIsRetired())
                .pensionProviderName(p.getPensionProviderName())
                .interestedInAdultCareHome(p.getInterestedInAdultCareHome())
                .hasHmo(p.getHasHmo())
                .hmoProviderName(p.getHmoProviderName())
                .hmoPolicyNumber(p.getHmoPolicyNumber())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}

