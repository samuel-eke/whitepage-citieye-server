package com.goldbyte.citieye_server.education.internal.repo;

import com.goldbyte.citieye_server.education.internal.model.ChildAcademicProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ChildAcademicProfileRepository extends JpaRepository<ChildAcademicProfile, Long> {
    Optional<ChildAcademicProfile> findByCitizenCode(String citizenCode);
}

