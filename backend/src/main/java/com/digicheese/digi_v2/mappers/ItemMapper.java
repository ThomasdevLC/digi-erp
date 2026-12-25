package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.ItemDTO;
import com.digicheese.digi_v2.models.Item;

public class ItemMapper {

    public static ItemDTO toDTO(Item item) {
        return new ItemDTO(
                item.getId(),
                item.getName(),
                item.getWeightGrams(),
                item.getLengthMm(),
                item.getWidthMm(),
                item.getHeightMm(),
                item.getVolumeMm3(),
                item.getPoints(),
                item.getValueCents(),
                item.getUpdatedBy(),
                item.getUpdatedAt());
    }
}
