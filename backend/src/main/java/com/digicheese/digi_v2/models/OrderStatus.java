package com.digicheese.digi_v2.models;

public enum OrderStatus {
    PENDING("En attente"),
    ONGOING("En préparation"),
    DONE("Expédiée");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
