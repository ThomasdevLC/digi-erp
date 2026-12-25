package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.mappers.HistoryMapper;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryEntry;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.repositories.HistoryEntryRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HistoryService implements IHistoryService {

    private final HistoryEntryRepository historyEntryRepository;

    public HistoryService(HistoryEntryRepository historyEntryRepository) {
        this.historyEntryRepository = historyEntryRepository;
    }

    // Always part of the transaction of the recorded action: both are saved, or none
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(HistoryType entityType, Integer entityId, HistoryAction action, String detail) {
        historyEntryRepository.save(new HistoryEntry(entityType, entityId, action, detail));
    }

    @Override
    public List<HistoryEntryDTO> getHistory(HistoryType entityType, Integer entityId) {
        return historyEntryRepository.findByEntityTypeAndEntityIdOrderByIdDesc(entityType, entityId).stream()
                .map(HistoryMapper::toDTO)
                .toList();
    }

    @Override
    public PageDTO<HistoryEntryDTO> getHistory(HistoryType entityType, Integer entityId, PaginationDTO pagination) {
        return PageDTO.of(
                historyEntryRepository.findByEntityTypeAndEntityIdOrderByIdDesc(
                        entityType, entityId, PageRequest.of(pagination.page(), pagination.size())),
                HistoryMapper::toDTO);
    }
}
