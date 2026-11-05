package com.goldbyte.citieye_server.health.internal.repo;

import com.goldbyte.citieye_server.health.internal.model.MaternalHealthProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MaternalHealthProfileRepository extends JpaRepository<MaternalHealthProfile, Long> {
    Optional<MaternalHealthProfile> findByCitizenCode(String citizenCode);
    boolean existsByCitizenCode(String citizenCode);
}

