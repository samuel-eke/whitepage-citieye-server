package com.goldbyte.citieye_server.citizen_profile.internal.repo;

import com.goldbyte.citieye_server.citizen_profile.internal.model.ChildVocationalTrade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ChildVocationalTradeRepository extends JpaRepository<ChildVocationalTrade, Long> {
    Optional<ChildVocationalTrade> findByCitizenCode(String citizenCode);
}

