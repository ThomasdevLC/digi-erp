package com.digicheese.digi_v2.dtos;

public enum StockSortField {
    NAME("item.name"),
    QUANTITY("quantity"),
    POINTS("item.points"),
    WEIGHT("item.weightGrams");

    private final String property;

    StockSortField(String property) {
        this.property = property;
    }

    public String getProperty() {
        return property;
    }
}
