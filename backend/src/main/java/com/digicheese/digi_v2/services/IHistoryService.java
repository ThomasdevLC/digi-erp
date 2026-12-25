package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.dtos.PageDTO;
import com.digicheese.digi_v2.dtos.PaginationDTO;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import java.util.List;

public interface IHistoryService {

    void record(HistoryType entityType, Integer entityId, HistoryAction action, String detail);

    List<HistoryEntryDTO> getHistory(HistoryType entityType, Integer entityId);

    PageDTO<HistoryEntryDTO> getHistory(HistoryType entityType, Integer entityId, PaginationDTO pagination);
}
