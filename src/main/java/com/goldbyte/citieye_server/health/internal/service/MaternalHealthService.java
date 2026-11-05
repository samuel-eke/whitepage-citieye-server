package com.goldbyte.citieye_server.health.internal.service;

import com.goldbyte.citieye_server.health.internal.dto.MaternalHealthProfileDto;
import com.goldbyte.citieye_server.health.internal.dto.SaveMaternalHealthRequest;
import com.goldbyte.citieye_server.health.internal.model.MaternalHealthProfile;
import com.goldbyte.citieye_server.health.internal.repo.MaternalHealthProfileRepository;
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

/**
 * Service managing maternal health and antenatal care (ANC) records.
 * Strictly decoupled from marital status to ensure equal healthcare access.
 */
@Service
public class MaternalHealthService {

    private static final Logger log = LoggerFactory.getLogger(MaternalHealthService.class);

    private final MaternalHealthProfileRepository maternalRepository;
    private final UserAuthPublicService userAuthPublicService;

    public MaternalHealthService(
            MaternalHealthProfileRepository maternalRepository,
            UserAuthPublicService userAuthPublicService) {
        this.maternalRepository = maternalRepository;
        this.userAuthPublicService = userAuthPublicService;
    }

    /**
     * Records or updates maternal health status and antenatal care.
     */
    @Transactional
    public MaternalHealthProfileDto saveOrUpdateProfile(String citizenCode, SaveMaternalHealthRequest request) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maternal health payload is required.");
        }

        String cleanCode = citizenCode.trim();

        // 1. Resolve age/DOB and verify adult eligibility (>= 16)
        Optional<LocalDate> dobOpt = userAuthPublicService.getCitizenDateOfBirth(cleanCode);
        if (dobOpt.isPresent()) {
            int age = Period.between(dobOpt.get(), LocalDate.now()).getYears();
            if (age < 16) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Maternal health tracking is restricted to adult citizens (16 years or older).");
            }
        }

        // 2. Resolve gender - restricted to female citizens
        String gender = userAuthPublicService.getCitizenGender(cleanCode)
                .map(g -> g.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Citizen profile or gender not found for citizen code: " + cleanCode));

        if (!"FEMALE".equalsIgnoreCase(gender)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Maternal health and antenatal care tracking is only applicable to female citizens.");
        }

        // 3. Decoupled Maternal Antenatal Rules
        if (request.getIsPregnant() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "isPregnant flag is required.");
        }

        boolean isPregnant = Boolean.TRUE.equals(request.getIsPregnant());
        Boolean hasStartedAntenatal = null;
        String antenatalHospitalName = null;
        LocalDate estimatedDueDate = null;
        Integer trimester = null;
        boolean highRiskPregnancyFlag = false;
        int ancVisitsCount = 0;
        String notes = request.getNotes() != null ? request.getNotes().trim() : null;

        if (isPregnant) {
            if (request.getHasStartedAntenatal() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "hasStartedAntenatal must be specified when pregnant.");
            }
            hasStartedAntenatal = Boolean.TRUE.equals(request.getHasStartedAntenatal());
            if (hasStartedAntenatal) {
                if (request.getAntenatalHospitalName() == null || request.getAntenatalHospitalName().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Antenatal hospital name is required when antenatal care has started.");
                }
                antenatalHospitalName = request.getAntenatalHospitalName().trim();
            }

            estimatedDueDate = request.getEstimatedDueDate();
            trimester = request.getTrimester();
            if (trimester != null && (trimester < 1 || trimester > 3)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trimester must be 1, 2, or 3.");
            }

            highRiskPregnancyFlag = Boolean.TRUE.equals(request.getHighRiskPregnancyFlag());
            ancVisitsCount = request.getAncVisitsCount() != null ? request.getAncVisitsCount() : 0;
            if (ancVisitsCount < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ANC visits count cannot be negative.");
            }
        } else {
            // Not pregnant - reset all gestational / antenatal attributes
            hasStartedAntenatal = false;
            antenatalHospitalName = null;
            estimatedDueDate = null;
            trimester = null;
            highRiskPregnancyFlag = false;
            ancVisitsCount = 0;
        }

        // 4. Find or create entity
        MaternalHealthProfile profile = maternalRepository.findByCitizenCode(cleanCode)
                .orElseGet(() -> {
                    MaternalHealthProfile p = new MaternalHealthProfile();
                    p.setCitizenCode(cleanCode);
                    p.setCreatedAt(OffsetDateTime.now());
                    return p;
                });

        profile.setIsPregnant(isPregnant);
        profile.setHasStartedAntenatal(hasStartedAntenatal);
        profile.setAntenatalHospitalName(antenatalHospitalName);
        profile.setEstimatedDueDate(estimatedDueDate);
        profile.setTrimester(trimester);
        profile.setHighRiskPregnancyFlag(highRiskPregnancyFlag);
        profile.setAncVisitsCount(ancVisitsCount);
        profile.setNotes(notes);
        profile.setUpdatedAt(OffsetDateTime.now());

        MaternalHealthProfile saved = maternalRepository.save(profile);
        return mapToDto(saved);
    }

    /**
     * Retrieves maternal health profile for the given citizen.
     */
    @Transactional(readOnly = true)
    public MaternalHealthProfileDto getProfile(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        String cleanCode = citizenCode.trim();
        return maternalRepository.findByCitizenCode(cleanCode)
                .map(this::mapToDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Maternal health profile not found for citizen code: " + cleanCode));
    }

    private MaternalHealthProfileDto mapToDto(MaternalHealthProfile p) {
        return MaternalHealthProfileDto.builder()
                .id(p.getId())
                .citizenCode(p.getCitizenCode())
                .isPregnant(p.getIsPregnant())
                .hasStartedAntenatal(p.getHasStartedAntenatal())
                .antenatalHospitalName(p.getAntenatalHospitalName())
                .estimatedDueDate(p.getEstimatedDueDate())
                .trimester(p.getTrimester())
                .highRiskPregnancyFlag(p.getHighRiskPregnancyFlag())
                .ancVisitsCount(p.getAncVisitsCount())
                .notes(p.getNotes())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}

