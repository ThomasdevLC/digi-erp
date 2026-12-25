package com.digicheese.digi_v2.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, length = 150)
    private String itemName;

    @Column(nullable = false)
    private int points;

    @Column(nullable = false)
    private int valueCents;

    protected OrderLine() {}

    // Name, points and value are copied: later changes of the item leave the order untouched
    public OrderLine(Order order, Item item, int quantity) {
        this.order = order;
        this.item = item;
        this.quantity = quantity;
        this.itemName = item.getName();
        this.points = item.getPoints();
        this.valueCents = item.getValueCents();
    }

    public Integer getId() {
        return id;
    }

    public Item getItem() {
        return item;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getItemName() {
        return itemName;
    }

    public int getPoints() {
        return points;
    }

    public int getValueCents() {
        return valueCents;
    }

    public long getTotalPoints() {
        return (long) points * quantity;
    }

    public long getTotalValueCents() {
        return (long) valueCents * quantity;
    }
}
