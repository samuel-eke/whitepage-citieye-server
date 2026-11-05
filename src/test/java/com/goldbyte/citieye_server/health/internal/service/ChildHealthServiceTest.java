package com.goldbyte.citieye_server.health.internal.service;

import com.goldbyte.citieye_server.health.internal.dto.*;
import com.goldbyte.citieye_server.health.internal.model.ChildClinicalEncounter;
import com.goldbyte.citieye_server.health.internal.model.ChildImmunization;
import com.goldbyte.citieye_server.health.internal.repo.ChildClinicalEncounterRepository;
import com.goldbyte.citieye_server.health.internal.repo.ChildImmunizationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChildHealthServiceTest {

    @Mock
    private ChildImmunizationRepository immunizationRepository;

    @Mock
    private ChildClinicalEncounterRepository clinicalEncounterRepository;

    @Mock
    private ChildHealthFileStorageService fileStorageService;

    @InjectMocks
    private ChildHealthService childHealthService;

    @Test
    @DisplayName("Log Immunization with card photo document")
    void testLogImmunization_withPhoto() {
        LogImmunizationRequest req = LogImmunizationRequest.builder()
                .vaccineName("BCG")
                .dateAdministered(LocalDate.of(2025, 1, 15))
                .facilityName("General Hospital Lagos")
                .batchNumber("BCG-2025-01")
                .build();

        MockMultipartFile photo = new MockMultipartFile(
                "cardPhoto", "card.jpg", "image/jpeg", "fake image content".getBytes());

        when(fileStorageService.storeFile(photo)).thenReturn("/uploads/immunization-cards/bcg_card.jpg");
        when(immunizationRepository.save(any(ChildImmunization.class))).thenAnswer(i -> {
            ChildImmunization imm = i.getArgument(0);
            imm.setId(1L);
            return imm;
        });

        ChildImmunizationDto dto = childHealthService.logImmunization("CTI-CH-001", req, photo);

        assertNotNull(dto);
        assertEquals("BCG", dto.getVaccineName());
        assertEquals("General Hospital Lagos", dto.getFacilityName());
        assertEquals("BCG-2025-01", dto.getBatchNumber());
        assertEquals("/uploads/immunization-cards/bcg_card.jpg", dto.getCardPhotoUrl());
    }

    @Test
    @DisplayName("Log Immunization without photo")
    void testLogImmunization_withoutPhoto() {
        LogImmunizationRequest req = LogImmunizationRequest.builder()
                .vaccineName("OPV 0")
                .dateAdministered(LocalDate.of(2025, 1, 15))
                .facilityName("PHC Ikeja")
                .build();

        when(immunizationRepository.save(any(ChildImmunization.class))).thenAnswer(i -> {
            ChildImmunization imm = i.getArgument(0);
            imm.setId(2L);
            return imm;
        });

        ChildImmunizationDto dto = childHealthService.logImmunization("CTI-CH-001", req, null);

        assertNotNull(dto);
        assertEquals("OPV 0", dto.getVaccineName());
        assertNull(dto.getCardPhotoUrl());
        verify(fileStorageService, never()).storeFile(any());
    }

    @Test
    @DisplayName("Get Immunization history")
    void testGetImmunizations() {
        ChildImmunization imm1 = new ChildImmunization();
        imm1.setId(1L);
        imm1.setCitizenCode("CTI-CH-001");
        imm1.setVaccineName("Penta 1");
        imm1.setDateAdministered(LocalDate.of(2025, 3, 1));
        imm1.setFacilityName("PHC Ikeja");
        imm1.setCreatedAt(OffsetDateTime.now());

        when(immunizationRepository.findAllByCitizenCodeOrderByDateAdministeredDesc("CTI-CH-001"))
                .thenReturn(List.of(imm1));

        List<ChildImmunizationDto> list = childHealthService.getImmunizations("CTI-CH-001");

        assertEquals(1, list.size());
        assertEquals("Penta 1", list.get(0).getVaccineName());
    }

    @Test
    @DisplayName("Log Clinical Encounter (hospital visit & ailment)")
    void testLogClinicalEncounter_success() {
        LogClinicalEncounterRequest req = LogClinicalEncounterRequest.builder()
                .hospitalName("LUTH Idi-Araba")
                .visitDate(LocalDate.of(2025, 4, 10))
                .ailment("Severe Malaria")
                .treatmentNotes("Prescribed Coartem and Paracetamol")
                .build();

        when(clinicalEncounterRepository.save(any(ChildClinicalEncounter.class))).thenAnswer(i -> {
            ChildClinicalEncounter enc = i.getArgument(0);
            enc.setId(10L);
            return enc;
        });

        ChildClinicalEncounterDto dto = childHealthService.logClinicalEncounter("CTI-CH-001", req);

        assertNotNull(dto);
        assertEquals("LUTH Idi-Araba", dto.getHospitalName());
        assertEquals("Severe Malaria", dto.getAilment());
        assertEquals("Prescribed Coartem and Paracetamol", dto.getTreatmentNotes());
    }

    @Test
    @DisplayName("Get Clinical Encounters history")
    void testGetClinicalEncounters() {
        ChildClinicalEncounter enc = new ChildClinicalEncounter();
        enc.setId(10L);
        enc.setCitizenCode("CTI-CH-001");
        enc.setHospitalName("LUTH");
        enc.setVisitDate(LocalDate.of(2025, 4, 10));
        enc.setAilment("Severe Malaria");
        enc.setCreatedAt(OffsetDateTime.now());

        when(clinicalEncounterRepository.findAllByCitizenCodeOrderByVisitDateDesc("CTI-CH-001"))
                .thenReturn(List.of(enc));

        List<ChildClinicalEncounterDto> list = childHealthService.getClinicalEncounters("CTI-CH-001");

        assertEquals(1, list.size());
        assertEquals("LUTH", list.get(0).getHospitalName());
    }
}

