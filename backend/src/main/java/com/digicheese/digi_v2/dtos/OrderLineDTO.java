package com.digicheese.digi_v2.dtos;

public record OrderLineDTO(
        Integer itemId,
        String itemName,
        int quantity,
        int points,
        int valueCents,
        long totalPoints,
        long totalValueCents,
        int availableQuantity) {}
