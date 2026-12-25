package com.digicheese.digi_v2.dtos;

import java.time.Instant;

public record InventorySummaryDTO(
        Integer id, Instant createdAt, String author, String comment, long itemCount, long gapCount) {}
