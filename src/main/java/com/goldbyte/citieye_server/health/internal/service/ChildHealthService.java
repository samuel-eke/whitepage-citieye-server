package com.goldbyte.citieye_server.health.internal.service;

import com.goldbyte.citieye_server.health.internal.dto.*;
import com.goldbyte.citieye_server.health.internal.model.ChildClinicalEncounter;
import com.goldbyte.citieye_server.health.internal.model.ChildImmunization;
import com.goldbyte.citieye_server.health.internal.repo.ChildClinicalEncounterRepository;
import com.goldbyte.citieye_server.health.internal.repo.ChildImmunizationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service managing child immunization logs (EPI schedule) and pediatric clinical encounters.
 */
@Service
public class ChildHealthService {

    private static final Logger log = LoggerFactory.getLogger(ChildHealthService.class);

    private final ChildImmunizationRepository immunizationRepository;
    private final ChildClinicalEncounterRepository clinicalEncounterRepository;
    private final ChildHealthFileStorageService fileStorageService;

    public ChildHealthService(
            ChildImmunizationRepository immunizationRepository,
            ChildClinicalEncounterRepository clinicalEncounterRepository,
            ChildHealthFileStorageService fileStorageService) {
        this.immunizationRepository = immunizationRepository;
        this.clinicalEncounterRepository = clinicalEncounterRepository;
        this.fileStorageService = fileStorageService;
    }

    /**
     * Logs a pediatric immunization record with optional immunization card document/photo.
     */
    @Transactional
    public ChildImmunizationDto logImmunization(
            String citizenCode,
            LogImmunizationRequest request,
            MultipartFile cardPhoto) {

        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Immunization payload is required.");
        }

        String cardPhotoUrl = null;
        if (cardPhoto != null && !cardPhoto.isEmpty()) {
            cardPhotoUrl = fileStorageService.storeFile(cardPhoto);
        }

        ChildImmunization immunization = new ChildImmunization();
        immunization.setCitizenCode(citizenCode.trim());
        immunization.setVaccineName(request.getVaccineName().trim());
        immunization.setDateAdministered(request.getDateAdministered());
        immunization.setFacilityName(request.getFacilityName().trim());
        immunization.setBatchNumber(request.getBatchNumber() != null ? request.getBatchNumber().trim() : null);
        immunization.setCardPhotoUrl(cardPhotoUrl);
        immunization.setCreatedAt(OffsetDateTime.now());

        ChildImmunization saved = immunizationRepository.save(immunization);
        log.info("Logged immunization '{}' for child citizen '{}'", saved.getVaccineName(), citizenCode);

        return mapToDto(saved);
    }

    /**
     * Retrieves all recorded immunizations for a child.
     */
    @Transactional(readOnly = true)
    public List<ChildImmunizationDto> getImmunizations(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        return immunizationRepository.findAllByCitizenCodeOrderByDateAdministeredDesc(citizenCode.trim())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Logs a pediatric hospital encounter / illness diagnosis.
     */
    @Transactional
    public ChildClinicalEncounterDto logClinicalEncounter(
            String citizenCode,
            LogClinicalEncounterRequest request) {

        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Clinical encounter payload is required.");
        }

        ChildClinicalEncounter encounter = new ChildClinicalEncounter();
        encounter.setCitizenCode(citizenCode.trim());
        encounter.setHospitalName(request.getHospitalName().trim());
        encounter.setVisitDate(request.getVisitDate());
        encounter.setAilment(request.getAilment().trim());
        encounter.setTreatmentNotes(request.getTreatmentNotes() != null ? request.getTreatmentNotes().trim() : null);
        encounter.setCreatedAt(OffsetDateTime.now());

        ChildClinicalEncounter saved = clinicalEncounterRepository.save(encounter);
        log.info("Logged clinical encounter for child citizen '{}' at hospital '{}'", citizenCode, saved.getHospitalName());

        return mapToDto(saved);
    }

    /**
     * Retrieves all clinical encounters for a child.
     */
    @Transactional(readOnly = true)
    public List<ChildClinicalEncounterDto> getClinicalEncounters(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        return clinicalEncounterRepository.findAllByCitizenCodeOrderByVisitDateDesc(citizenCode.trim())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private ChildImmunizationDto mapToDto(ChildImmunization imm) {
        return ChildImmunizationDto.builder()
                .id(imm.getId())
                .citizenCode(imm.getCitizenCode())
                .vaccineName(imm.getVaccineName())
                .dateAdministered(imm.getDateAdministered())
                .facilityName(imm.getFacilityName())
                .batchNumber(imm.getBatchNumber())
                .cardPhotoUrl(imm.getCardPhotoUrl())
                .createdAt(imm.getCreatedAt())
                .build();
    }

    private ChildClinicalEncounterDto mapToDto(ChildClinicalEncounter enc) {
        return ChildClinicalEncounterDto.builder()
                .id(enc.getId())
                .citizenCode(enc.getCitizenCode())
                .hospitalName(enc.getHospitalName())
                .visitDate(enc.getVisitDate())
                .ailment(enc.getAilment())
                .treatmentNotes(enc.getTreatmentNotes())
                .createdAt(enc.getCreatedAt())
                .build();
    }
}

