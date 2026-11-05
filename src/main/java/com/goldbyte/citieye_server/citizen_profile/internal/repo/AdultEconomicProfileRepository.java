package com.goldbyte.citieye_server.citizen_profile.internal.repo;

import com.goldbyte.citieye_server.citizen_profile.internal.model.AdultEconomicProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdultEconomicProfileRepository extends JpaRepository<AdultEconomicProfile, Long> {
    Optional<AdultEconomicProfile> findByCitizenCode(String citizenCode);
}

