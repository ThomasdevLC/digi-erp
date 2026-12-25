package com.digicheese.digi_v2.dtos;

public record ParcelDTO(
        String packagingName,
        int packagingLengthMm,
        int packagingWidthMm,
        int packagingHeightMm,
        int packagingWeightGrams,
        long itemsVolumeMm3,
        int fillRatePercent,
        int totalWeightGrams,
        String shippingFeeLabel,
        int shippingCents) {}
