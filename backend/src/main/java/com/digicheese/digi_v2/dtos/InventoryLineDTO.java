package com.digicheese.digi_v2.dtos;

public record InventoryLineDTO(Integer itemId, String itemName, int expectedQuantity, int countedQuantity, int gap) {}
