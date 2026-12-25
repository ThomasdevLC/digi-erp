package com.digicheese.digi_v2.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "stocks")
public class Stock extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false, unique = true)
    private Item item;

    @Column(nullable = false)
    private int quantity;

    protected Stock() {}

    public Stock(Item item, int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("La quantité en stock ne peut pas être négative");
        }
        this.item = item;
        this.quantity = quantity;
    }

    // Quantity noticed on the shelves: correction or inventory
    public void adjustTo(int newQuantity) {
        if (newQuantity < 0) {
            throw new IllegalArgumentException("La quantité en stock ne peut pas être négative");
        }
        quantity = newQuantity;
    }

    public void takeOut(int removedQuantity) {
        if (removedQuantity <= 0 || removedQuantity > quantity) {
            throw new IllegalArgumentException("Sortie de stock impossible : " + removedQuantity);
        }
        quantity -= removedQuantity;
    }

    @Override
    public Integer getId() {
        return id;
    }

    public Item getItem() {
        return item;
    }

    public int getQuantity() {
        return quantity;
    }
}
