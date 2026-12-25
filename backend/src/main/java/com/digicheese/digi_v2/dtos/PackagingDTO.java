package com.digicheese.digi_v2.dtos;

import java.time.Instant;

public record PackagingDTO(
        Integer id,
        String name,
        int lengthMm,
        int widthMm,
        int heightMm,
        long volumeMm3,
        int weightGrams,
        String updatedBy,
        Instant updatedAt) {}
