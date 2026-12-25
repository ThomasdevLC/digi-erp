package com.digicheese.digi_v2.models;

public enum StockCorrectionReason {
    RECEPTION("Réception"),
    LOSS("Casse ou perte"),
    CORRECTION("Correction");

    private final String label;

    StockCorrectionReason(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
