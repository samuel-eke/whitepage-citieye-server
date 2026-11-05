package com.goldbyte.citieye_server.health.internal.repo;

import com.goldbyte.citieye_server.health.internal.model.ChildClinicalEncounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChildClinicalEncounterRepository extends JpaRepository<ChildClinicalEncounter, Long> {
    List<ChildClinicalEncounter> findAllByCitizenCodeOrderByVisitDateDesc(String citizenCode);
}

