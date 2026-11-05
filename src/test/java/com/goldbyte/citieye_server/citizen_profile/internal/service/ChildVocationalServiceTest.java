package com.goldbyte.citieye_server.citizen_profile.internal.service;

import com.goldbyte.citieye_server.citizen_profile.internal.dto.ChildVocationalTradeDto;
import com.goldbyte.citieye_server.citizen_profile.internal.dto.ChildVocationalTradeRequest;
import com.goldbyte.citieye_server.citizen_profile.internal.model.ChildVocationalTrade;
import com.goldbyte.citieye_server.citizen_profile.internal.repo.ChildVocationalTradeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChildVocationalServiceTest {

    @Mock
    private ChildVocationalTradeRepository tradeRepository;

    @InjectMocks
    private ChildVocationalService childVocationalService;

    @Test
    @DisplayName("Save new vocational trade apprenticeship")
    void testSaveTrade_new() {
        ChildVocationalTradeRequest req = ChildVocationalTradeRequest.builder()
                .tradeType("Carpentry and Joinery")
                .trainingCenterOrMasterName("Master Aliu Workshop")
                .centerAddress("12 Sawmill Road, Benin City")
                .registrationDate(LocalDate.of(2025, 2, 1))
                .durationInMonths(18)
                .build();

        when(tradeRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.empty());
        when(tradeRepository.save(any(ChildVocationalTrade.class))).thenAnswer(i -> {
            ChildVocationalTrade t = i.getArgument(0);
            t.setId(1L);
            return t;
        });

        ChildVocationalTradeDto dto = childVocationalService.saveOrUpdateTrade("CTI-CH-001", req);

        assertNotNull(dto);
        assertEquals("Carpentry and Joinery", dto.getTradeType());
        assertEquals("Master Aliu Workshop", dto.getTrainingCenterOrMasterName());
        assertEquals(18, dto.getDurationInMonths());
    }

    @Test
    @DisplayName("Update existing vocational trade apprenticeship")
    void testSaveTrade_update() {
        ChildVocationalTrade existing = new ChildVocationalTrade();
        existing.setId(1L);
        existing.setCitizenCode("CTI-CH-001");
        existing.setTradeType("Carpentry");
        existing.setCreatedAt(OffsetDateTime.now());

        ChildVocationalTradeRequest req = ChildVocationalTradeRequest.builder()
                .tradeType("Automotive Mechanics")
                .trainingCenterOrMasterName("Chidi Auto Center")
                .centerAddress("5 Airport Road")
                .registrationDate(LocalDate.of(2025, 5, 1))
                .durationInMonths(24)
                .build();

        when(tradeRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(existing));
        when(tradeRepository.save(any(ChildVocationalTrade.class))).thenAnswer(i -> i.getArgument(0));

        ChildVocationalTradeDto dto = childVocationalService.saveOrUpdateTrade("CTI-CH-001", req);

        assertNotNull(dto);
        assertEquals("Automotive Mechanics", dto.getTradeType());
        assertEquals("Chidi Auto Center", dto.getTrainingCenterOrMasterName());
        assertEquals(24, dto.getDurationInMonths());
    }

    @Test
    @DisplayName("Get vocational trade record")
    void testGetTrade() {
        ChildVocationalTrade trade = new ChildVocationalTrade();
        trade.setId(1L);
        trade.setCitizenCode("CTI-CH-001");
        trade.setTradeType("Tailoring");
        trade.setTrainingCenterOrMasterName("Mama Joy Fashion");
        trade.setCenterAddress("7 Market St");
        trade.setRegistrationDate(LocalDate.of(2025, 1, 10));
        trade.setDurationInMonths(12);

        when(tradeRepository.findByCitizenCode("CTI-CH-001")).thenReturn(Optional.of(trade));

        Optional<ChildVocationalTradeDto> result = childVocationalService.getTrade("CTI-CH-001");

        assertTrue(result.isPresent());
        assertEquals("Tailoring", result.get().getTradeType());
    }
}

