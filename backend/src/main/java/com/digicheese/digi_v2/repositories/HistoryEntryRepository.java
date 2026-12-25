package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.HistoryEntry;
import com.digicheese.digi_v2.models.HistoryType;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

// Entries can only be added and read, never changed nor deleted
public interface HistoryEntryRepository extends Repository<HistoryEntry, Long> {

    HistoryEntry save(HistoryEntry entry);

    List<HistoryEntry> findByEntityTypeAndEntityIdOrderByIdDesc(HistoryType entityType, Integer entityId);

    Page<HistoryEntry> findByEntityTypeAndEntityIdOrderByIdDesc(
            HistoryType entityType, Integer entityId, Pageable pageable);
}
