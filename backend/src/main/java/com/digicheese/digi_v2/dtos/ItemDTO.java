package com.digicheese.digi_v2.dtos;

import java.time.Instant;

public record ItemDTO(
        Integer id,
        String name,
        int weightGrams,
        int lengthMm,
        int widthMm,
        int heightMm,
        long volumeMm3,
        int points,
        int valueCents,
        String updatedBy,
        Instant updatedAt) {}
