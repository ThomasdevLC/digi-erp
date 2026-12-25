package com.digicheese.digi_v2.models;

import com.digicheese.digi_v2.config.CurrentUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "inventories")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(length = 500)
    private String comment;

    @OneToMany(mappedBy = "inventory", cascade = CascadeType.PERSIST)
    @OrderBy("itemName, id")
    private List<InventoryLine> lines = new ArrayList<>();

    protected Inventory() {}

    public Inventory(String comment) {
        this.author = CurrentUser.name();
        this.createdAt = Instant.now();
        this.comment = comment;
    }

    public Integer getId() {
        return id;
    }

    public String getAuthor() {
        return author;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getComment() {
        return comment;
    }

    public List<InventoryLine> getLines() {
        return lines;
    }
}
