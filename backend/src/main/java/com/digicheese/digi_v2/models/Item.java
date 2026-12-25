package com.digicheese.digi_v2.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "items")
public class Item {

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

    protected Item() {}

    public Item(String name, int weightGrams, int lengthMm, int widthMm, int heightMm, int points) {
        this.name = name;
        this.weightGrams = weightGrams;
        this.lengthMm = lengthMm;
        this.widthMm = widthMm;
        this.heightMm = heightMm;
        this.points = points;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getWeightGrams() {
        return weightGrams;
    }

    public int getLengthMm() {
        return lengthMm;
    }

    public int getWidthMm() {
        return widthMm;
    }

    public int getHeightMm() {
        return heightMm;
    }

    public int getPoints() {
        return points;
    }

    public long getVolumeMm3() {
        return (long) lengthMm * widthMm * heightMm;
    }
}
