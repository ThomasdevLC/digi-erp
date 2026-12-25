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
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "inventory_lines")
public class InventoryLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    // Null once the item is deleted
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private Item item;

    @Column(nullable = false, length = 150)
    private String itemName;

    @Column(nullable = false)
    private int expectedQuantity;

    @Column(nullable = false)
    private int countedQuantity;

    protected InventoryLine() {}

    public InventoryLine(Inventory inventory, Item item, int expectedQuantity, int countedQuantity) {
        this.inventory = inventory;
        this.item = item;
        this.itemName = item.getName();
        this.expectedQuantity = expectedQuantity;
        this.countedQuantity = countedQuantity;
    }

    public Integer getId() {
        return id;
    }

    public Item getItem() {
        return item;
    }

    public String getItemName() {
        return itemName;
    }

    public int getExpectedQuantity() {
        return expectedQuantity;
    }

    public int getCountedQuantity() {
        return countedQuantity;
    }

    public int getGap() {
        return countedQuantity - expectedQuantity;
    }
}
