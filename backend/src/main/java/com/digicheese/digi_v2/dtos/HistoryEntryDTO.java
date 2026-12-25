package com.digicheese.digi_v2.dtos;

import com.digicheese.digi_v2.models.HistoryAction;
import java.time.Instant;

public record HistoryEntryDTO(Long id, HistoryAction action, String author, Instant createdAt, String detail) {}
