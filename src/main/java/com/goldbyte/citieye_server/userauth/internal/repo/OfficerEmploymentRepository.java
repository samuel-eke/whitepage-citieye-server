package com.goldbyte.citieye_server.userauth.internal.repo;

import com.goldbyte.citieye_server.userauth.internal.model.OfficerEmployment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OfficerEmploymentRepository extends JpaRepository<OfficerEmployment, Long> {
    Optional<OfficerEmployment> findByOfficerCode(String officerCode);
    Optional<OfficerEmployment> findByOfficerId(Long officerId);
    boolean existsByOfficerCode(String officerCode);
    void deleteByOfficerCode(String officerCode);
}

