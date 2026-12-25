package com.digicheese.digi_v2.mappers;

import com.digicheese.digi_v2.dtos.InventoryDTO;
import com.digicheese.digi_v2.dtos.InventoryLineDTO;
import com.digicheese.digi_v2.models.Inventory;
import com.digicheese.digi_v2.models.InventoryLine;

public class InventoryMapper {

    public static InventoryDTO toDTO(Inventory inventory) {
        return new InventoryDTO(
                inventory.getId(),
                inventory.getCreatedAt(),
                inventory.getAuthor(),
                inventory.getComment(),
                inventory.getLines().stream().map(InventoryMapper::toLineDTO).toList());
    }

    private static InventoryLineDTO toLineDTO(InventoryLine line) {
        return new InventoryLineDTO(
                line.getItem() == null ? null : line.getItem().getId(),
                line.getItemName(),
                line.getExpectedQuantity(),
                line.getCountedQuantity(),
                line.getGap());
    }
}
