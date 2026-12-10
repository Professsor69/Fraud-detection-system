package com.example.fraud.dto;

import com.example.fraud.model.WatchlistEntry;
import com.example.fraud.model.WatchlistType;

import java.time.LocalDateTime;

public record WatchlistEntryDTO(
        Long id,
        WatchlistType entryType,
        String matchValue,
        String reason,
        boolean active,
        String createdBy,
        LocalDateTime createdAt
) {
    public static WatchlistEntryDTO fromEntity(WatchlistEntry e) {
        return new WatchlistEntryDTO(
                e.getId(),
                e.getEntryType(),
                e.getMatchValue(),
                e.getReason(),
                e.isActive(),
                e.getCreatedBy(),
                e.getCreatedAt()
        );
    }
}
