package com.goldbyte.citieye_server.citizen_profile.internal.repo;

import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultFamilyProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdultFamilyProfileRepository extends JpaRepository<AdultFamilyProfile, Long> {
    Optional<AdultFamilyProfile> findByCitizenCode(String citizenCode);
    boolean existsByCitizenCode(String citizenCode);
}

