package com.goldbyte.citieye_server.health.internal.repo;

import com.goldbyte.citieye_server.health.internal.model.ChildImmunization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChildImmunizationRepository extends JpaRepository<ChildImmunization, Long> {
    List<ChildImmunization> findAllByCitizenCodeOrderByDateAdministeredAsc(String citizenCode);

    List<ChildImmunization> findAllByCitizenCodeOrderByDateAdministeredDesc(String citizenCode);
}
