package com.digicheese.digi_v2.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

// Copy of the packaging, weight and shipping cost of an order at the time of its validation
@Embeddable
public record Parcel(
        @Column(length = 150) String packagingName,
        Integer packagingLengthMm,
        Integer packagingWidthMm,
        Integer packagingHeightMm,
        Integer packagingWeightGrams,
        @Column(name = "items_volume_mm3") Long itemsVolumeMm3,
        Integer fillRatePercent,
        Integer totalWeightGrams,
        @Column(length = 100) String shippingFeeLabel,
        Integer shippingCents) {}
