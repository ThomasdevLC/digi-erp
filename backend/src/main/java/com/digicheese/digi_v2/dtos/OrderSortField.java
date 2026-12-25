package com.digicheese.digi_v2.dtos;

public enum OrderSortField {
    NUMBER("id"),
    CUSTOMER("customer.lastname");

    private final String property;

    OrderSortField(String property) {
        this.property = property;
    }

    public String getProperty() {
        return property;
    }
}
