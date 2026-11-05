package com.goldbyte.citieye_server.userauth.internal.service;

import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import com.goldbyte.citieye_server.userauth.internal.model.AdminUser;
import com.goldbyte.citieye_server.userauth.internal.model.CitizenAuthEntity;
import com.goldbyte.citieye_server.userauth.internal.repo.AdminUserRepository;
import com.goldbyte.citieye_server.userauth.internal.repo.CitizenRegRepo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserAuthPublicServiceImpl implements UserAuthPublicService {

    private final AdminUserRepository adminUserRepository;
    private final CitizenLifecycleService citizenLifecycleService;
    private final CitizenRegRepo citizenRegRepo;

    public UserAuthPublicServiceImpl(
            AdminUserRepository adminUserRepository,
            CitizenLifecycleService citizenLifecycleService,
            CitizenRegRepo citizenRegRepo) {
        this.adminUserRepository = adminUserRepository;
        this.citizenLifecycleService = citizenLifecycleService;
        this.citizenRegRepo = citizenRegRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> getOfficerStateOfResidence(String officerCode) {
        if (officerCode == null || officerCode.isBlank()) {
            return Optional.empty();
        }
        return adminUserRepository.findFirstByCitizenCode(officerCode.trim())
                .filter(user -> user.getStateOfResidence() != null)
                .map(user -> user.getStateOfResidence().name().replace('_', ' '));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> getOfficerResidenceLga(String officerCode) {
        if (officerCode == null || officerCode.isBlank()) {
            return Optional.empty();
        }
        return adminUserRepository.findFirstByCitizenCode(officerCode.trim())
                .map(user -> user.getResidenceLga() != null && !user.getResidenceLga().isBlank()
                        ? user.getResidenceLga()
                        : user.getLga())
                .filter(lga -> lga != null && !lga.isBlank());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAuthorizedForChild(String callerCitizenCode, String childCitizenCode, Authentication authentication) {
        return citizenLifecycleService.isAuthorizedForChild(callerCitizenCode, childCitizenCode, authentication);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> getCitizenGender(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            return Optional.empty();
        }
        String cleanCode = citizenCode.trim();
        Optional<String> gender = citizenRegRepo.findFirstByCitizenCode(cleanCode)
                .filter(c -> c.getGender() != null)
                .map(c -> c.getGender().name().toUpperCase(Locale.ROOT));
        if (gender.isPresent()) {
            return gender;
        }
        return adminUserRepository.findFirstByCitizenCode(cleanCode)
                .filter(u -> u.getGender() != null)
                .map(u -> u.getGender().name().toUpperCase(Locale.ROOT));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LocalDate> getCitizenDateOfBirth(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            return Optional.empty();
        }
        String cleanCode = citizenCode.trim();
        Optional<LocalDate> dob = citizenRegRepo.findFirstByCitizenCode(cleanCode)
                .map(CitizenAuthEntity::getDateOfBirth);
        if (dob.isPresent()) {
            return dob;
        }
        return adminUserRepository.findFirstByCitizenCode(cleanCode)
                .map(AdminUser::getDateOfBirth);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAdultNinCompliant(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            return false;
        }
        String cleanCode = citizenCode.trim();
        Optional<CitizenAuthEntity> citizenOpt = citizenRegRepo.findFirstByCitizenCode(cleanCode);
        if (citizenOpt.isEmpty()) {
            return false;
        }
        CitizenAuthEntity citizen = citizenOpt.get();
        LocalDate dob = citizen.getDateOfBirth();
        int age = citizenLifecycleService.calculateAge(dob);
        if (age < 18) {
            // Minors (<16) and youth in 2-year grace period (16-17) are compliant
            return true;
        }
        // Citizens aged 18 and older must have provided an individual adult NIN
        return citizen.getNin() != null && !citizen.getNin().isBlank();
    }
}
