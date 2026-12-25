package com.digicheese.digi_v2.dtos;

public enum CustomerSortField {
    LASTNAME("lastname"),
    FIRSTNAME("firstname"),
    EMAIL("email");

    private final String property;

    CustomerSortField(String property) {
        this.property = property;
    }

    public String getProperty() {
        return property;
    }
}
