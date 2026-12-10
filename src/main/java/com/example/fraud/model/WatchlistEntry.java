package com.example.fraud.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "watchlist_entries", indexes = {
        @Index(name = "idx_watchlist_active_type", columnList = "active, entryType")
})
@Getter
@Setter
@NoArgsConstructor
public class WatchlistEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WatchlistType entryType;

    @Column(nullable = false, length = 160)
    private String matchValue;

    @Column(nullable = false, length = 255)
    private String reason;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, length = 160)
    private String createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public WatchlistEntry(WatchlistType entryType, String matchValue, String reason, String createdBy) {
        this.entryType = entryType;
        this.matchValue = matchValue;
        this.reason = reason;
        this.createdBy = createdBy;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }
}
