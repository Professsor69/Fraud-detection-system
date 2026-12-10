package com.example.fraud.service;

import com.example.fraud.dto.*;
import com.example.fraud.model.FraudRuleConfig;
import com.example.fraud.model.Transaction;
import com.example.fraud.model.TransactionStatus;
import com.example.fraud.model.User;
import com.example.fraud.repository.TransactionRepository;
import com.example.fraud.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class TransactionService {

    private static final List<String> SAMPLE_LOCATIONS = List.of(
            "USA", "Canada", "UK", "France", "Germany", "Japan", "India", "Singapore", "UAE", "Nigeria"
    );
    private static final List<String> SAMPLE_MERCHANTS = List.of(
            "Apex Retail", "CloudStream Billing", "Global Air Travel", "Metro Grocery", "ByteMart Electronics", "Luxury Watches Ltd"
    );

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final FraudDetectionEngine fraudDetectionEngine;
    private final FraudRuleConfigService ruleConfigService;
    private final WatchlistService watchlistService;
    private final AuditLogService auditLogService;
    private final LatencyMetricsService latencyMetricsService;

    public TransactionService(
            TransactionRepository transactionRepository,
            UserRepository userRepository,
            FraudDetectionEngine fraudDetectionEngine,
            FraudRuleConfigService ruleConfigService,
            WatchlistService watchlistService,
            AuditLogService auditLogService,
            LatencyMetricsService latencyMetricsService
    ) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.fraudDetectionEngine = fraudDetectionEngine;
        this.ruleConfigService = ruleConfigService;
        this.watchlistService = watchlistService;
        this.auditLogService = auditLogService;
        this.latencyMetricsService = latencyMetricsService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDTO getGlobalSummaryStats() {
        long approvedCount = transactionRepository.countByStatus(TransactionStatus.APPROVED);
        long flaggedCount = transactionRepository.countByStatus(TransactionStatus.FLAGGED);
        long pendingCount = transactionRepository.countByStatus(TransactionStatus.PENDING);
        long total = approvedCount + flaggedCount + pendingCount;

        BigDecimal approvedAmt = transactionRepository.sumAmountByStatus(TransactionStatus.APPROVED);
        BigDecimal flaggedAmt = transactionRepository.sumAmountByStatus(TransactionStatus.FLAGGED);
        double avgEval = Math.round(transactionRepository.averageEvaluationTimeMs() * 100.0) / 100.0;

        return new DashboardSummaryDTO(
                total, approvedCount, flaggedCount, pendingCount,
                approvedAmt, flaggedAmt, avgEval, latencyMetricsService.getMedianMs(), true
        );
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDTO getUserSummaryStats(User user) {
        long approvedCount = transactionRepository.countByUserAndStatus(user, TransactionStatus.APPROVED);
        long flaggedCount = transactionRepository.countByUserAndStatus(user, TransactionStatus.FLAGGED);
        long pendingCount = transactionRepository.countByUserAndStatus(user, TransactionStatus.PENDING);
        long total = approvedCount + flaggedCount + pendingCount;

        BigDecimal approvedAmt = transactionRepository.sumAmountByUserAndStatus(user, TransactionStatus.APPROVED);
        BigDecimal flaggedAmt = transactionRepository.sumAmountByUserAndStatus(user, TransactionStatus.FLAGGED);
        double avgEval = Math.round(transactionRepository.averageEvaluationTimeMs() * 100.0) / 100.0;

        return new DashboardSummaryDTO(
                total, approvedCount, flaggedCount, pendingCount,
                approvedAmt, flaggedAmt, avgEval, latencyMetricsService.getMedianMs(), true
        );
    }

    @Transactional(readOnly = true)
    public MetricsDTO getMetrics() {
        long totalTxns = transactionRepository.count();
        long flaggedTxns = transactionRepository.countByStatus(TransactionStatus.FLAGGED);
        double flaggedRate = totalTxns == 0 ? 0.0 : Math.round((flaggedTxns * 10000.0 / totalTxns)) / 100.0;

        return new MetricsDTO(
                latencyMetricsService.getTotalRequests(),
                latencyMetricsService.getMedianMs(),
                latencyMetricsService.getP95Ms(),
                latencyMetricsService.getAverageMs(),
                Math.round(transactionRepository.averageEvaluationTimeMs() * 100.0) / 100.0,
                totalTxns,
                flaggedTxns,
                flaggedRate
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDTO getAnalytics() {
        List<Transaction> all = transactionRepository.findTop100ByOrderByTimestampDesc();

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        statusCounts.put("APPROVED", transactionRepository.countByStatus(TransactionStatus.APPROVED));
        statusCounts.put("PENDING", transactionRepository.countByStatus(TransactionStatus.PENDING));
        statusCounts.put("FLAGGED", transactionRepository.countByStatus(TransactionStatus.FLAGGED));

        Map<String, Long> ruleHits = new LinkedHashMap<>();
        long low = 0, elevated = 0, medium = 0, high = 0;
        Map<String, long[]> locMap = new LinkedHashMap<>();

        for (Transaction txn : all) {
            int score = txn.getRiskScore();
            if (score < 20) low++;
            else if (score < 35) elevated++;
            else if (score < 60) medium++;
            else high++;

            if (txn.getTriggeredRules() != null && !txn.getTriggeredRules().isBlank()) {
                for (String rawRule : txn.getTriggeredRules().split(";")) {
                    String trimmed = rawRule.trim();
                    if (trimmed.isEmpty()) continue;
                    String code = trimmed.contains(" ") ? trimmed.substring(0, trimmed.indexOf(' ')) : trimmed;
                    ruleHits.merge(code, 1L, Long::sum);
                }
            }

            String loc = txn.getLocation() != null ? txn.getLocation() : "Unknown";
            long[] counts = locMap.computeIfAbsent(loc, k -> new long[2]);
            counts[0]++;
            if (txn.getStatus() == TransactionStatus.FLAGGED) {
                counts[1]++;
            }
        }

        List<AnalyticsDTO.RiskBucket> riskDistribution = List.of(
                new AnalyticsDTO.RiskBucket("0-19 (Low)", low),
                new AnalyticsDTO.RiskBucket("20-34 (Elevated)", elevated),
                new AnalyticsDTO.RiskBucket("35-59 (Review)", medium),
                new AnalyticsDTO.RiskBucket("60-100 (Flagged)", high)
        );

        List<AnalyticsDTO.LocationStat> topLocations = locMap.entrySet().stream()
                .map(e -> new AnalyticsDTO.LocationStat(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted((a, b) -> Long.compare(b.totalCount(), a.totalCount()))
                .limit(8)
                .toList();

        return new AnalyticsDTO(statusCounts, ruleHits, riskDistribution, topLocations);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponseDTO> findTransactionsByUser(User user) {
        return transactionRepository.findByUserOrderByTimestampDesc(user)
                .stream()
                .map(TransactionResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponseDTO> searchAdminTransactions(TransactionStatus statusFilter,
                                                                String query,
                                                                Integer minRisk,
                                                                Boolean disputedOnly) {
        List<Transaction> base = (statusFilter == null)
                ? transactionRepository.findTop100ByOrderByTimestampDesc()
                : transactionRepository.findTop100ByStatusOrderByTimestampDesc(statusFilter);

        String q = (query == null) ? "" : query.trim().toLowerCase(Locale.ROOT);
        int minScore = (minRisk == null) ? 0 : minRisk;

        return base.stream()
                .filter(t -> t.getRiskScore() >= minScore)
                .filter(t -> !Boolean.TRUE.equals(disputedOnly) || t.isDisputed())
                .filter(t -> q.isEmpty()
                        || (t.getTransactionRef() != null && t.getTransactionRef().toLowerCase(Locale.ROOT).contains(q))
                        || (t.getUsername() != null && t.getUsername().toLowerCase(Locale.ROOT).contains(q))
                        || (t.getLocation() != null && t.getLocation().toLowerCase(Locale.ROOT).contains(q))
                        || (t.getMerchantName() != null && t.getMerchantName().toLowerCase(Locale.ROOT).contains(q)))
                .map(TransactionResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public TransactionResponseDTO createAndEvaluateTransaction(TransactionRequestDTO request, User user, String ipAddress) {
        if (user.isAccountLocked()) {
            auditLogService.record(
                    user.getEmail(),
                    user.getRole().name(),
                    "BLOCKED_LOCKED_ACCOUNT",
                    "TRANSACTION",
                    "N/A",
                    "Blocked transaction attempt on frozen account: " + user.getLockReason(),
                    ipAddress
            );
            throw new AccessDeniedException("Account is frozen due to security review: "
                    + (user.getLockReason() != null ? user.getLockReason() : "Contact administrator"));
        }

        long evalStartNanos = System.nanoTime();

        FraudRuleConfig config = ruleConfigService.getConfig();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime velocityCutoff = now.minusSeconds(config.getVelocityWindowSeconds());

        long recentCount = transactionRepository.countByUserAndTimestampAfter(user, velocityCutoff);
        Optional<Transaction> previousTxn = transactionRepository.findTopByUserOrderByTimestampDesc(user);
        BigDecimal avgApproved = transactionRepository.averageApprovedAmountByUser(user);

        String merchant = (request.merchantName() != null && !request.merchantName().isBlank())
                ? request.merchantName().trim() : "Online Merchant";
        String cardNum = (request.cardNumber() != null && !request.cardNumber().isBlank())
                ? request.cardNumber().trim() : "4111-XXXX-XXXX-4242";
        String effectiveIp = (ipAddress != null && !ipAddress.isBlank()) ? ipAddress : "127.0.0.1";

        List<String> watchlistHits = watchlistService.findHits(effectiveIp, cardNum, merchant, request.location());

        BigDecimal amount = BigDecimal.valueOf(request.amount());
        FraudDetectionEngine.EvaluationResult eval = fraudDetectionEngine.evaluate(
                amount,
                request.location(),
                now,
                user,
                config,
                recentCount,
                previousTxn.orElse(null),
                avgApproved,
                watchlistHits
        );

        double totalCheckMs = (System.nanoTime() - evalStartNanos) / 1_000_000.0;

        Transaction txn = new Transaction();
        txn.setTransactionRef("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        txn.setAmount(amount);
        txn.setCurrency(request.currency() != null && !request.currency().isBlank() ? request.currency() : "USD");
        txn.setLocation(request.location().trim());
        txn.setMerchantName(merchant);
        txn.setCardNumber(cardNum);
        txn.setAccountNumber(request.accountNumber() != null && !request.accountNumber().isBlank()
                ? request.accountNumber().trim()
                : (user.getAccountNumber() != null ? user.getAccountNumber() : "ACC-0001-9988"));
        txn.setIpAddress(effectiveIp);
        txn.setTimestamp(now);
        txn.setStatus(eval.status());
        txn.setRiskScore(eval.riskScore());
        txn.setTriggeredRules(String.join("; ", eval.triggeredRules()));
        txn.setEvaluationTimeMs(totalCheckMs);
        txn.setUser(user);
        txn.setUsername(user.getUsername());

        Transaction saved = transactionRepository.save(txn);

        String auditAction = switch (saved.getStatus()) {
            case FLAGGED -> "FRAUD_FLAGGED";
            case PENDING -> "TRANSACTION_HELD_FOR_REVIEW";
            case APPROVED -> "TRANSACTION_APPROVED";
        };
        auditLogService.record(
                user.getEmail(),
                user.getRole().name(),
                auditAction,
                "TRANSACTION",
                saved.getTransactionRef(),
                String.format("Amount=$%s, Location=%s, RiskScore=%d, Rules=[%s], CheckTime=%.2fms",
                        saved.getAmount(), saved.getLocation(), saved.getRiskScore(),
                        saved.getTriggeredRules(), saved.getEvaluationTimeMs()),
                effectiveIp
        );

        return TransactionResponseDTO.fromEntity(saved);
    }

    @Transactional
    public TransactionResponseDTO disputeTransaction(Long id, User user, String reason, String ipAddress) {
        Transaction txn = transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + id));
        if (!txn.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only dispute your own transactions.");
        }
        if (txn.getStatus() == TransactionStatus.APPROVED) {
            throw new IllegalStateException("Approved transactions do not require an appeal.");
        }
        txn.setDisputed(true);
        txn.setDisputeReason(reason.trim());
        txn.setDisputedAt(LocalDateTime.now());
        if (txn.getStatus() == TransactionStatus.FLAGGED) {
            txn.setStatus(TransactionStatus.PENDING);
        }

        Transaction saved = transactionRepository.save(txn);

        auditLogService.record(
                user.getEmail(),
                user.getRole().name(),
                "USER_DISPUTE_SUBMITTED",
                "TRANSACTION",
                saved.getTransactionRef(),
                "Submitted verification appeal: " + saved.getDisputeReason(),
                ipAddress
        );
        return TransactionResponseDTO.fromEntity(saved);
    }

    @Transactional
    public TransactionResponseDTO reviewTransaction(Long id, TransactionStatus newStatus, String notes,
                                                    String adminEmail, String ipAddress) {
        Transaction txn = transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found: " + id));

        TransactionStatus previousStatus = txn.getStatus();
        txn.setStatus(newStatus);
        txn.setReviewedBy(adminEmail);
        txn.setReviewedAt(LocalDateTime.now());
        txn.setReviewNotes(notes != null ? notes.trim() : "");

        Transaction saved = transactionRepository.save(txn);

        auditLogService.record(
                adminEmail,
                "ROLE_ADMIN",
                newStatus == TransactionStatus.APPROVED ? "ADMIN_TXN_APPROVED" : "ADMIN_TXN_FLAGGED",
                "TRANSACTION",
                saved.getTransactionRef(),
                String.format("Status changed %s -> %s. Notes: %s",
                        previousStatus, newStatus, saved.getReviewNotes()),
                ipAddress
        );

        return TransactionResponseDTO.fromEntity(saved);
    }

    @Transactional
    public TransactionResponseDTO generateRandomTransaction(String adminEmail, String ipAddress) {
        List<User> users = userRepository.findAll().stream()
                .filter(u -> u.getRole().name().equals("ROLE_USER") && !u.isAccountLocked())
                .toList();
        User targetUser = users.isEmpty()
                ? userRepository.findAll().getFirst()
                : users.get(ThreadLocalRandom.current().nextInt(users.size()));

        double amount = Math.round((15.0 + ThreadLocalRandom.current().nextDouble() * 6500.0) * 100.0) / 100.0;
        String location = SAMPLE_LOCATIONS.get(ThreadLocalRandom.current().nextInt(SAMPLE_LOCATIONS.size()));
        String merchant = SAMPLE_MERCHANTS.get(ThreadLocalRandom.current().nextInt(SAMPLE_MERCHANTS.size()));

        TransactionRequestDTO dto = new TransactionRequestDTO(
                amount,
                location,
                "USD",
                merchant,
                "4532-8910-4421-" + (1000 + ThreadLocalRandom.current().nextInt(8999)),
                targetUser.getAccountNumber()
        );
        return createAndEvaluateTransaction(dto, targetUser, ipAddress);
    }

    @Transactional(readOnly = true)
    public List<AdminUserSummaryDTO> getAdminUsers() {
        return userRepository.findAll().stream()
                .map(u -> new AdminUserSummaryDTO(
                        u.getId(),
                        u.getUsername(),
                        u.getFullName(),
                        u.getEmail(),
                        u.getCountry(),
                        u.getRole(),
                        u.isAccountLocked(),
                        u.getLockReason(),
                        transactionRepository.countByUser(u),
                        transactionRepository.countByUserAndStatus(u, TransactionStatus.FLAGGED),
                        u.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public AdminUserSummaryDTO setUserLockState(Long userId, boolean locked, String reason,
                                                String adminEmail, String ipAddress) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        if (target.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new IllegalStateException("Administrators cannot freeze their own active account.");
        }

        target.setAccountLocked(locked);
        target.setLockReason(locked ? (reason != null && !reason.isBlank() ? reason.trim() : "Frozen by administrator") : null);
        User saved = userRepository.save(target);

        auditLogService.record(
                adminEmail,
                "ROLE_ADMIN",
                locked ? "USER_ACCOUNT_LOCKED" : "USER_ACCOUNT_UNLOCKED",
                "USER",
                saved.getEmail(),
                locked ? "Account frozen: " + saved.getLockReason() : "Account unfrozen",
                ipAddress
        );

        return new AdminUserSummaryDTO(
                saved.getId(),
                saved.getUsername(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getCountry(),
                saved.getRole(),
                saved.isAccountLocked(),
                saved.getLockReason(),
                transactionRepository.countByUser(saved),
                transactionRepository.countByUserAndStatus(saved, TransactionStatus.FLAGGED),
                saved.getCreatedAt()
        );
    }
}
