package com.goldbyte.citieye_server.education.internal.repo;

import com.goldbyte.citieye_server.education.internal.model.AdultTertiaryProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdultTertiaryProfileRepository extends JpaRepository<AdultTertiaryProfile, Long> {
    Optional<AdultTertiaryProfile> findByCitizenCode(String citizenCode);
}

