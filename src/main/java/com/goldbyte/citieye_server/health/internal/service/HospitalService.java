package com.goldbyte.citieye_server.health.internal.service;

import com.goldbyte.citieye_server.health.HospitalRegisteredEvent;
import com.goldbyte.citieye_server.health.internal.model.Hospital;
import com.goldbyte.citieye_server.health.internal.repo.HospitalRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service for registering and querying hospitals/healthcare facilities logged by field officers.
 * Enforces role-based state jurisdiction isolation: field officers can only register and view
 * hospitals located within their assigned state of residence. Super Administrators and Agency
 * Administrators retain global access across all jurisdictions.
 */
@Service
public class HospitalService {

    private final HospitalRepository hospitalRepository;
    private final UserAuthPublicService userAuthPublicService;
    private final ApplicationEventPublisher eventPublisher;

    public HospitalService(HospitalRepository hospitalRepository,
                           UserAuthPublicService userAuthPublicService,
                           ApplicationEventPublisher eventPublisher) {
        this.hospitalRepository = hospitalRepository;
        this.userAuthPublicService = userAuthPublicService;
        this.eventPublisher = eventPublisher;
    }

    public boolean isSuperAdmin(Authentication auth) {
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a -> {
            String authority = a.getAuthority();
            return authority.equalsIgnoreCase("super_admin") ||
                    authority.equalsIgnoreCase("ROLE_super_admin") ||
                    authority.equalsIgnoreCase("agency_admin") ||
                    authority.equalsIgnoreCase("ROLE_agency_admin");
        });
    }

    /**
     * Resolves the jurisdiction state for an officer by checking their AdminUser profile.
     */
    public String resolveOfficerState(String officerCode) {
        if (officerCode == null || officerCode.isBlank()) {
            return null;
        }
        Optional<String> officerState = userAuthPublicService.getOfficerStateOfResidence(officerCode.trim());
        return officerState.filter(s -> !s.isBlank()).orElse(null);
    }

    /**
     * Registers a new hospital facility.
     */
    @Transactional
    public Hospital registerHospital(Hospital hospital, String officerCode, Authentication auth) {
        if (hospital.getHospitalName() == null || hospital.getHospitalName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hospital name is required.");
        }
        if (hospital.getHospitalType() == null || hospital.getHospitalType().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hospital type is required.");
        }
        if (hospital.getLga() == null || hospital.getLga().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hospital LGA is required.");
        }
        if (hospital.getAddress() == null || hospital.getAddress().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hospital physical address is required.");
        }

        boolean superAdmin = isSuperAdmin(auth);
        String officerState = resolveOfficerState(officerCode);

        if (!superAdmin) {
            if (officerState == null || officerState.isBlank()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden. Officer has no assigned state of residence.");
            }
            if (hospital.getState() != null && !hospital.getState().isBlank()) {
                if (!hospital.getState().trim().equalsIgnoreCase(officerState.trim())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "Forbidden. You can only register hospitals in your assigned state of residence: " + officerState);
                }
            } else {
                hospital.setState(officerState);
            }
        } else {
            if (hospital.getState() == null || hospital.getState().isBlank()) {
                hospital.setState(officerState != null ? officerState : "Edo");
            }
        }

        // Prevent duplicate registration of the same hospital name within the same LGA
        if (hospitalRepository.existsByHospitalNameIgnoreCaseAndLgaIgnoreCase(
                hospital.getHospitalName().trim(), hospital.getLga().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A hospital with the name '" + hospital.getHospitalName() + "' already exists in LGA: " + hospital.getLga());
        }

        hospital.setHospitalName(hospital.getHospitalName().trim());
        hospital.setHospitalType(hospital.getHospitalType().trim().toUpperCase());
        hospital.setCategory(hospital.getCategory() != null ? hospital.getCategory().trim().toUpperCase() : "PUBLIC");
        hospital.setState(hospital.getState().trim());
        hospital.setLga(hospital.getLga().trim());
        if (hospital.getWard() != null) hospital.setWard(hospital.getWard().trim());
        hospital.setAddress(hospital.getAddress().trim());
        if (hospital.getContactPhone() != null) hospital.setContactPhone(hospital.getContactPhone().trim());
        if (hospital.getContactEmail() != null) hospital.setContactEmail(hospital.getContactEmail().trim());
        if (hospital.getRegistrationNumber() != null) hospital.setRegistrationNumber(hospital.getRegistrationNumber().trim());
        if (hospital.getBedCapacity() == null || hospital.getBedCapacity() < 0) hospital.setBedCapacity(0);
        if (hospital.getHasEmergencyServices() == null) hospital.setHasEmergencyServices(false);
        if (hospital.getHasMaternityServices() == null) hospital.setHasMaternityServices(false);
        if (hospital.getHasAmbulanceServices() == null) hospital.setHasAmbulanceServices(false);

        hospital.setRegisteredByOfficerCode(officerCode.trim());
        hospital.setIsActive(true);
        hospital.setCreatedAt(OffsetDateTime.now());
        hospital.setUpdatedAt(OffsetDateTime.now());

        Hospital saved = hospitalRepository.save(hospital);

        eventPublisher.publishEvent(new HospitalRegisteredEvent(
                saved.getId(),
                saved.getHospitalName(),
                saved.getHospitalType(),
                saved.getState(),
                saved.getLga(),
                saved.getRegisteredByOfficerCode(),
                saved.getCreatedAt()
        ));

        return saved;
    }

    /**
     * Lists hospitals filtered by jurisdiction state, LGA, type, category, and search query.
     */
    @Transactional(readOnly = true)
    public List<Hospital> getHospitals(String lga, String type, String category, String query, String officerCode, Authentication auth) {
        boolean superAdmin = isSuperAdmin(auth);
        String officerState = resolveOfficerState(officerCode);

        if (!superAdmin && (officerState == null || officerState.isBlank())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden. Officer has no assigned state of residence.");
        }

        List<Hospital> hospitals;
        if (superAdmin) {
            if (lga != null && !lga.isBlank()) {
                hospitals = hospitalRepository.findAllByLgaIgnoreCase(lga.trim());
            } else {
                hospitals = hospitalRepository.findAll();
            }
        } else {
            if (lga != null && !lga.isBlank()) {
                hospitals = hospitalRepository.findAllByStateIgnoreCaseAndLgaIgnoreCase(officerState, lga.trim());
            } else {
                hospitals = hospitalRepository.findAllByStateIgnoreCase(officerState);
            }
        }

        return hospitals.stream()
                .filter(h -> type == null || type.isBlank() || h.getHospitalType().equalsIgnoreCase(type.trim()))
                .filter(h -> category == null || category.isBlank() || h.getCategory().equalsIgnoreCase(category.trim()))
                .filter(h -> {
                    if (query == null || query.isBlank()) return true;
                    String q = query.trim().toLowerCase();
                    return (h.getHospitalName() != null && h.getHospitalName().toLowerCase().contains(q)) ||
                            (h.getAddress() != null && h.getAddress().toLowerCase().contains(q)) ||
                            (h.getRegistrationNumber() != null && h.getRegistrationNumber().toLowerCase().contains(q));
                })
                .toList();
    }

    /**
     * Retrieves a single hospital by ID, enforcing state jurisdiction isolation.
     */
    @Transactional(readOnly = true)
    public Hospital getHospitalById(Long hospitalId, String officerCode, Authentication auth) {
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Hospital not found with ID: " + hospitalId));

        if (!isSuperAdmin(auth)) {
            String officerState = resolveOfficerState(officerCode);
            if (officerState == null || !officerState.equalsIgnoreCase(hospital.getState())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Forbidden. You can only view hospitals in your assigned state of residence: " + officerState);
            }
        }

        return hospital;
    }

    /**
     * Updates an existing hospital record.
     */
    @Transactional
    public Hospital updateHospital(Long hospitalId, Hospital updateDetails, String officerCode, Authentication auth) {
        Hospital existing = getHospitalById(hospitalId, officerCode, auth);

        if (updateDetails.getHospitalName() != null && !updateDetails.getHospitalName().isBlank()) {
            existing.setHospitalName(updateDetails.getHospitalName().trim());
        }
        if (updateDetails.getHospitalType() != null && !updateDetails.getHospitalType().isBlank()) {
            existing.setHospitalType(updateDetails.getHospitalType().trim().toUpperCase());
        }
        if (updateDetails.getCategory() != null && !updateDetails.getCategory().isBlank()) {
            existing.setCategory(updateDetails.getCategory().trim().toUpperCase());
        }
        if (updateDetails.getAddress() != null && !updateDetails.getAddress().isBlank()) {
            existing.setAddress(updateDetails.getAddress().trim());
        }
        if (updateDetails.getWard() != null) {
            existing.setWard(updateDetails.getWard().trim());
        }
        if (updateDetails.getContactPhone() != null) {
            existing.setContactPhone(updateDetails.getContactPhone().trim());
        }
        if (updateDetails.getContactEmail() != null) {
            existing.setContactEmail(updateDetails.getContactEmail().trim());
        }
        if (updateDetails.getRegistrationNumber() != null) {
            existing.setRegistrationNumber(updateDetails.getRegistrationNumber().trim());
        }
        if (updateDetails.getBedCapacity() != null && updateDetails.getBedCapacity() >= 0) {
            existing.setBedCapacity(updateDetails.getBedCapacity());
        }
        if (updateDetails.getHasEmergencyServices() != null) {
            existing.setHasEmergencyServices(updateDetails.getHasEmergencyServices());
        }
        if (updateDetails.getHasMaternityServices() != null) {
            existing.setHasMaternityServices(updateDetails.getHasMaternityServices());
        }
        if (updateDetails.getHasAmbulanceServices() != null) {
            existing.setHasAmbulanceServices(updateDetails.getHasAmbulanceServices());
        }

        existing.setUpdatedAt(OffsetDateTime.now());
        return hospitalRepository.save(existing);
    }
}
