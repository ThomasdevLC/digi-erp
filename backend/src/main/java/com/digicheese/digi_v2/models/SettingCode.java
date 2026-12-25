package com.digicheese.digi_v2.models;

public enum SettingCode {
    PACKAGING_FILL_RATE("Taux de remplissage des emballages (%)", 1, 100);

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
