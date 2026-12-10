package com.example.fraud.service;

import com.example.fraud.dto.WatchlistEntryDTO;
import com.example.fraud.dto.WatchlistRequestDTO;
import com.example.fraud.model.WatchlistEntry;
import com.example.fraud.repository.WatchlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final AuditLogService auditLogService;

    public WatchlistService(WatchlistRepository watchlistRepository, AuditLogService auditLogService) {
        this.watchlistRepository = watchlistRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<WatchlistEntryDTO> getAllEntries() {
        return watchlistRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(WatchlistEntryDTO::fromEntity)
                .toList();
    }

    @Transactional
    public WatchlistEntryDTO addEntry(WatchlistRequestDTO request, String adminEmail, String ipAddress) {
        String normalizedValue = request.matchValue().trim();
        if (watchlistRepository.existsByEntryTypeAndMatchValueIgnoreCaseAndActiveTrue(
                request.entryType(), normalizedValue)) {
            throw new IllegalStateException("An active watchlist entry already exists for " + normalizedValue);
        }
        WatchlistEntry entry = new WatchlistEntry(
                request.entryType(),
                normalizedValue,
                request.reason().trim(),
                adminEmail
        );
        WatchlistEntry saved = watchlistRepository.save(entry);
        auditLogService.record(
                adminEmail,
                "ROLE_ADMIN",
                "WATCHLIST_ENTRY_ADDED",
                "WATCHLIST",
                String.valueOf(saved.getId()),
                String.format("Added %s='%s' (%s)", saved.getEntryType(), saved.getMatchValue(), saved.getReason()),
                ipAddress
        );
        return WatchlistEntryDTO.fromEntity(saved);
    }

    @Transactional
    public WatchlistEntryDTO setEntryActive(Long id, boolean active, String adminEmail, String ipAddress) {
        WatchlistEntry entry = watchlistRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Watchlist entry not found: " + id));
        entry.setActive(active);
        WatchlistEntry saved = watchlistRepository.save(entry);
        auditLogService.record(
                adminEmail,
                "ROLE_ADMIN",
                active ? "WATCHLIST_ENTRY_ENABLED" : "WATCHLIST_ENTRY_DISABLED",
                "WATCHLIST",
                String.valueOf(saved.getId()),
                String.format("%s %s='%s'", active ? "Enabled" : "Disabled", saved.getEntryType(), saved.getMatchValue()),
                ipAddress
        );
        return WatchlistEntryDTO.fromEntity(saved);
    }

    @Transactional
    public void deleteEntry(Long id, String adminEmail, String ipAddress) {
        WatchlistEntry entry = watchlistRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Watchlist entry not found: " + id));
        watchlistRepository.delete(entry);
        auditLogService.record(
                adminEmail,
                "ROLE_ADMIN",
                "WATCHLIST_ENTRY_DELETED",
                "WATCHLIST",
                String.valueOf(id),
                String.format("Deleted %s='%s'", entry.getEntryType(), entry.getMatchValue()),
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public List<String> findHits(String ipAddress, String cardNumber, String merchantName, String location) {
        List<WatchlistEntry> active = watchlistRepository.findByActiveTrueOrderByCreatedAtDesc();
        if (active.isEmpty()) {
            return List.of();
        }
        List<String> hits = new ArrayList<>();
        String ipNorm = normalize(ipAddress);
        String cardNorm = normalize(cardNumber);
        String merchantNorm = normalize(merchantName);
        String locationNorm = normalize(location);

        for (WatchlistEntry entry : active) {
            String target = normalize(entry.getMatchValue());
            if (target.isEmpty()) continue;

            boolean matched = switch (entry.getEntryType()) {
                case IP_ADDRESS -> ipNorm.equals(target);
                case CARD_NUMBER -> cardNorm.equals(target) || (target.length() >= 4 && cardNorm.endsWith(target));
                case MERCHANT -> merchantNorm.contains(target);
                case LOCATION -> locationNorm.contains(target);
            };
            if (matched) {
                hits.add(entry.getEntryType().name() + "=" + entry.getMatchValue());
            }
        }
        return hits;
    }

    private static String normalize(String val) {
        return val == null ? "" : val.trim().toLowerCase(Locale.ROOT);
    }
}
