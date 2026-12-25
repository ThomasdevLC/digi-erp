package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.models.HistoryEntry;

public class HistoryMapper {

    public static HistoryEntryDTO toDTO(HistoryEntry entry) {
        return new HistoryEntryDTO(
                entry.getId(), entry.getAction(), entry.getAuthor(), entry.getCreatedAt(), entry.getDetail());
    }
}
