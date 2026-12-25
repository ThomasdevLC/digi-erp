package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.StockDTO;
import com.digicheese.digi_v2.models.Item;
import com.digicheese.digi_v2.models.Stock;

public class StockMapper {

    public static StockDTO toDTO(Stock stock) {
        Item item = stock.getItem();
        return new StockDTO(
                stock.getId(),
                item.getId(),
                item.getName(),
                stock.getQuantity(),
                item.getPoints(),
                item.getValueCents(),
                item.getWeightGrams(),
                item.getLengthMm(),
                item.getWidthMm(),
                item.getHeightMm(),
                item.getVolumeMm3());
    }
}
