package com.digicheese.digi_v2.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "items")
public class Item extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private int weightGrams;

    @Column(nullable = false)
    private int lengthMm;

    @Column(nullable = false)
    private int widthMm;

    @Column(nullable = false)
    private int heightMm;

    @Column(nullable = false)
    private int points;

    @Column(nullable = false)
    private int valueCents;

    public Item() {}

    public Item(String name, int weightGrams, int lengthMm, int widthMm, int heightMm, int points, int valueCents) {
        this.name = name;
        this.weightGrams = weightGrams;
        this.lengthMm = lengthMm;
        this.widthMm = widthMm;
        this.heightMm = heightMm;
        this.points = points;
        this.valueCents = valueCents;
    }

    @Override
    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getWeightGrams() {
        return weightGrams;
    }

    public void setWeightGrams(int weightGrams) {
        this.weightGrams = weightGrams;
    }

    public int getLengthMm() {
        return lengthMm;
    }

    public void setLengthMm(int lengthMm) {
        this.lengthMm = lengthMm;
    }

    public int getWidthMm() {
        return widthMm;
    }

    public void setWidthMm(int widthMm) {
        this.widthMm = widthMm;
    }

    public int getHeightMm() {
        return heightMm;
    }

    public void setHeightMm(int heightMm) {
        this.heightMm = heightMm;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    public int getValueCents() {
        return valueCents;
    }

    public void setValueCents(int valueCents) {
        this.valueCents = valueCents;
    }

    public long getVolumeMm3() {
        return (long) lengthMm * widthMm * heightMm;
    }
}
