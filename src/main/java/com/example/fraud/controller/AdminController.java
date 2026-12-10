package com.example.fraud.controller;

import com.example.fraud.dto.*;
import com.example.fraud.model.TransactionStatus;
import com.example.fraud.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final TransactionService transactionService;
    private final AuditLogService auditLogService;
    private final FraudRuleConfigService ruleConfigService;
    private final FraudSimulationService simulationService;
    private final WatchlistService watchlistService;
    private final CsvExportService csvExportService;

    public AdminController(
            TransactionService transactionService,
            AuditLogService auditLogService,
            FraudRuleConfigService ruleConfigService,
            FraudSimulationService simulationService,
            WatchlistService watchlistService,
            CsvExportService csvExportService
    ) {
        this.transactionService = transactionService;
        this.auditLogService = auditLogService;
        this.ruleConfigService = ruleConfigService;
        this.simulationService = simulationService;
        this.watchlistService = watchlistService;
        this.csvExportService = csvExportService;
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponseDTO>> getAllTransactions(
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Integer minRisk,
            @RequestParam(required = false) Boolean disputedOnly
    ) {
        return ResponseEntity.ok(transactionService.searchAdminTransactions(status, query, minRisk, disputedOnly));
    }

    @GetMapping(value = "/transactions/export", produces = "text/csv")
    public ResponseEntity<String> exportTransactionsCsv(
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) String query,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        List<TransactionResponseDTO> rows = transactionService.searchAdminTransactions(status, query, null, null);
        String csv = csvExportService.toTransactionsCsv(rows);
        auditLogService.record(
                authentication.getName(),
                "ROLE_ADMIN",
                "TRANSACTIONS_EXPORTED",
                "EXPORT",
                "CSV",
                "Exported " + rows.size() + " transactions to CSV",
                httpRequest.getRemoteAddr()
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"transactions-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @PostMapping("/transactions/{id}/review")
    public ResponseEntity<TransactionResponseDTO> reviewTransaction(
            @PathVariable Long id,
            @Valid @RequestBody TransactionReviewRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(transactionService.reviewTransaction(
                id, request.status(), request.notes(), authentication.getName(), httpRequest.getRemoteAddr()
        ));
    }

    @PostMapping("/transactions/random")
    public ResponseEntity<TransactionResponseDTO> addRandomTransaction(
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(transactionService.generateRandomTransaction(
                authentication.getName(), httpRequest.getRemoteAddr()
        ));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLogDTO>> getAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor
    ) {
        return ResponseEntity.ok(auditLogService.getRecentLogs(action, actor));
    }

    @GetMapping(value = "/audit-logs/export", produces = "text/csv")
    public ResponseEntity<String> exportAuditLogsCsv(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor
    ) {
        List<AuditLogDTO> logs = auditLogService.getRecentLogs(action, actor);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit-logs.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csvExportService.toAuditLogsCsv(logs));
    }

    @GetMapping("/analytics")
    public ResponseEntity<AnalyticsDTO> getAnalytics() {
        return ResponseEntity.ok(transactionService.getAnalytics());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserSummaryDTO>> getUsers() {
        return ResponseEntity.ok(transactionService.getAdminUsers());
    }

    @PostMapping("/users/{id}/lock")
    public ResponseEntity<AdminUserSummaryDTO> setUserLock(
            @PathVariable Long id,
            @RequestBody UserLockRequestDTO request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(transactionService.setUserLockState(
                id, request.locked(), request.reason(), authentication.getName(), httpRequest.getRemoteAddr()
        ));
    }

    @GetMapping("/watchlist")
    public ResponseEntity<List<WatchlistEntryDTO>> getWatchlist() {
        return ResponseEntity.ok(watchlistService.getAllEntries());
    }

    @PostMapping("/watchlist")
    public ResponseEntity<WatchlistEntryDTO> addWatchlistEntry(
            @Valid @RequestBody WatchlistRequestDTO request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(watchlistService.addEntry(
                request, authentication.getName(), httpRequest.getRemoteAddr()
        ));
    }

    @PatchMapping("/watchlist/{id}")
    public ResponseEntity<WatchlistEntryDTO> toggleWatchlistEntry(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return ResponseEntity.ok(watchlistService.setEntryActive(
                id, active, authentication.getName(), httpRequest.getRemoteAddr()
        ));
    }

    @DeleteMapping("/watchlist/{id}")
    public ResponseEntity<Void> deleteWatchlistEntry(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        watchlistService.deleteEntry(id, authentication.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/rules")
    public ResponseEntity<FraudRuleConfigDTO> getRules() {
        return ResponseEntity.ok(FraudRuleConfigDTO.fromEntity(ruleConfigService.getConfig()));
    }

    @PutMapping("/rules")
    public ResponseEntity<FraudRuleConfigDTO> updateRules(
            @Valid @RequestBody FraudRuleConfigDTO dto,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ruleConfigService.updateConfig(
                dto, authentication.getName(), httpRequest.getRemoteAddr()
        ));
    }

    @PostMapping("/simulate")
    public ResponseEntity<SimulationReportDTO> runSimulation(
            @RequestParam(defaultValue = "200") int count,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(simulationService.runSimulation(
                count, authentication.getName(), httpRequest.getRemoteAddr()
        ));
    }

    @GetMapping("/metrics")
    public ResponseEntity<MetricsDTO> getMetrics() {
        return ResponseEntity.ok(transactionService.getMetrics());
    }
}
