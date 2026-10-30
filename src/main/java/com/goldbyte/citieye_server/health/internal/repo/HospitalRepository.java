package com.goldbyte.citieye_server.health.internal.repo;

import com.goldbyte.citieye_server.health.internal.model.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface HospitalRepository extends JpaRepository<Hospital, Long>, JpaSpecificationExecutor<Hospital> {

    List<Hospital> findAllByStateIgnoreCase(String state);

    List<Hospital> findAllByStateIgnoreCaseAndLgaIgnoreCase(String state, String lga);

    List<Hospital> findAllByLgaIgnoreCase(String lga);

    List<Hospital> findAllByRegisteredByOfficerCode(String officerCode);

    List<Hospital> findByIdIn(Collection<Long> ids);

    boolean existsByHospitalNameIgnoreCaseAndLgaIgnoreCase(String hospitalName, String lga);

    Optional<Hospital> findFirstByHospitalNameIgnoreCaseAndLgaIgnoreCase(String hospitalName, String lga);
}
