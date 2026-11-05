package com.goldbyte.citieye_server.citizen_profile.internal.service;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.ChildVocationalTradeDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.ChildVocationalTradeRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.model.ChildVocationalTrade;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.ChildVocationalTradeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Service managing minor vocational apprenticeships and trade tracking.
 */
@Service
public class ChildVocationalService {

    private static final Logger log = LoggerFactory.getLogger(ChildVocationalService.class);

    private final ChildVocationalTradeRepository tradeRepository;

    public ChildVocationalService(ChildVocationalTradeRepository tradeRepository) {
        this.tradeRepository = tradeRepository;
    }

    /**
     * Saves or updates a minor citizen's vocational apprenticeship record.
     */
    @Transactional
    public ChildVocationalTradeDto saveOrUpdateTrade(String citizenCode, ChildVocationalTradeRequest req) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }
        if (req == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vocational trade payload is required.");
        }

        ChildVocationalTrade trade = tradeRepository.findByCitizenCode(citizenCode.trim())
                .orElseGet(() -> {
                    ChildVocationalTrade t = new ChildVocationalTrade();
                    t.setCitizenCode(citizenCode.trim());
                    t.setCreatedAt(OffsetDateTime.now());
                    return t;
                });

        trade.setTradeType(req.getTradeType().trim());
        trade.setTrainingCenterOrMasterName(req.getTrainingCenterOrMasterName().trim());
        trade.setCenterAddress(req.getCenterAddress().trim());
        trade.setRegistrationDate(req.getRegistrationDate());
        trade.setDurationInMonths(req.getDurationInMonths());
        trade.setUpdatedAt(OffsetDateTime.now());

        ChildVocationalTrade saved = tradeRepository.save(trade);
        log.info("Saved vocational trade '{}' for minor citizen '{}'", saved.getTradeType(), citizenCode);

        return mapToDto(saved);
    }

    /**
     * Retrieves the vocational trade record for a minor citizen.
     */
    @Transactional(readOnly = true)
    public Optional<ChildVocationalTradeDto> getTrade(String citizenCode) {
        if (citizenCode == null || citizenCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Citizen code is required.");
        }

        return tradeRepository.findByCitizenCode(citizenCode.trim()).map(this::mapToDto);
    }

    private ChildVocationalTradeDto mapToDto(ChildVocationalTrade trade) {
        return ChildVocationalTradeDto.builder()
                .id(trade.getId())
                .citizenCode(trade.getCitizenCode())
                .tradeType(trade.getTradeType())
                .trainingCenterOrMasterName(trade.getTrainingCenterOrMasterName())
                .centerAddress(trade.getCenterAddress())
                .registrationDate(trade.getRegistrationDate())
                .durationInMonths(trade.getDurationInMonths())
                .createdAt(trade.getCreatedAt())
                .updatedAt(trade.getUpdatedAt())
                .build();
    }
}

