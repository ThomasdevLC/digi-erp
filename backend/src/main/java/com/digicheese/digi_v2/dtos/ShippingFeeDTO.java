package com.digicheese.digi_v2.dtos;

import java.time.Instant;

public record ShippingFeeDTO(
        Integer id, String label, int maxWeightGrams, int priceCents, String updatedBy, Instant updatedAt) {}
