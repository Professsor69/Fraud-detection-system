package com.example.fraud.repository;

import com.example.fraud.model.WatchlistEntry;
import com.example.fraud.model.WatchlistType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WatchlistRepository extends JpaRepository<WatchlistEntry, Long> {
    List<WatchlistEntry> findByActiveTrueOrderByCreatedAtDesc();
    List<WatchlistEntry> findAllByOrderByCreatedAtDesc();
    boolean existsByEntryTypeAndMatchValueIgnoreCaseAndActiveTrue(WatchlistType entryType, String matchValue);
}
