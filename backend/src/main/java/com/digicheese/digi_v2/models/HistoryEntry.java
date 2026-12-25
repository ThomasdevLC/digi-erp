package com.digicheese.digi_v2.models;

import com.digicheese.digi_v2.config.CurrentUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "history_entries")
public class HistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private HistoryType entityType;

    @Column(nullable = false)
    private Integer entityId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HistoryAction action;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false, length = 1000)
    private String detail;

    protected HistoryEntry() {}

    public HistoryEntry(HistoryType entityType, Integer entityId, HistoryAction action, String detail) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.detail = detail;
        this.author = CurrentUser.name();
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public HistoryType getEntityType() {
        return entityType;
    }

    public Integer getEntityId() {
        return entityId;
    }

    public HistoryAction getAction() {
        return action;
    }

    public String getAuthor() {
        return author;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getDetail() {
        return detail;
    }
}
