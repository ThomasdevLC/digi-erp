package com.digicheese.digi_v2.dtos;

public record StockDTO(
        Integer id,
        Integer itemId,
        String itemName,
        int quantity,
        int points,
        int weightGrams,
        int lengthMm,
        int widthMm,
        int heightMm,
        long volumeMm3) {}
