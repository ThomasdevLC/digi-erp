package com.digicheese.digi_v2.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "shipping_fees")
public class ShippingFee extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(nullable = false)
    private int maxWeightGrams;

    @Column(nullable = false)
    private int priceCents;

    public ShippingFee() {}

    public ShippingFee(String label, int maxWeightGrams, int priceCents) {
        this.label = label;
        this.maxWeightGrams = maxWeightGrams;
        this.priceCents = priceCents;
    }

    @Override
    public Integer getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public int getMaxWeightGrams() {
        return maxWeightGrams;
    }

    public void setMaxWeightGrams(int maxWeightGrams) {
        this.maxWeightGrams = maxWeightGrams;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public void setPriceCents(int priceCents) {
        this.priceCents = priceCents;
    }
}
