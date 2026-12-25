package com.digicheese.digi_v2.models;

public enum CommunicationType {
    CONFIRMATION("confirmation", "confirmation de commande"),
    SHIPMENT("avis-expedition", "avis d'expédition");

    // Part of the address of the API
    private final String path;
    private final String label;

    CommunicationType(String path, String label) {
        this.path = path;
        this.label = label;
    }

    public String getPath() {
        return path;
    }

    public String getLabel() {
        return label;
    }
}
