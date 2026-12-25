package com.digicheese.digi_v2.models;

public enum SettingCode {
    PACKAGING_FILL_RATE("Taux de remplissage des emballages (%)", 1, 100),
    STOCK_ALERT_THRESHOLD("Seuil d'alerte des stocks (quantité minimale)", 0, 1_000_000);

    private final String label;
    private final int min;
    private final int max;

    SettingCode(String label, int min, int max) {
        this.label = label;
        this.min = min;
        this.max = max;
    }

    public String getLabel() {
        return label;
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }
}
