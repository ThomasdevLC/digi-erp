package com.digicheese.digi_v2.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

public record PackagingOptionDTO(
        Integer packagingId,
        String name,
        int lengthMm,
        int widthMm,
        int heightMm,
        long volumeMm3,
        int fillPercent,
        int weightGrams,
        long totalWeightGrams,
        String shippingFeeLabel,
        Integer shippingCents,

        @Schema(description = "Raison pour laquelle l'emballage ne peut pas être validé, absente s'il peut l'être")
        String unavailableReason) {}
