package com.example.fraud.service;

import com.example.fraud.model.FraudRuleConfig;
import com.example.fraud.model.Transaction;
import com.example.fraud.model.TransactionStatus;
import com.example.fraud.model.User;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Deterministic rule-based fraud detection engine scoring transactions across three core axes:
 * 1. Speed (sliding-window transaction velocity & impossible travel km/h)
 * 2. Amount (static high/critical thresholds & user historical spend anomaly)
 * 3. Location (foreign-country mismatch & high-risk jurisdiction matching)
 */
@Service
public class FraudDetectionEngine {

    public record EvaluationResult(
            int riskScore,
            TransactionStatus status,
            List<String> triggeredRules,
            double evaluationTimeMs
    ) {}

    private final GeoLocationService geoLocationService;

    public FraudDetectionEngine(GeoLocationService geoLocationService) {
        this.geoLocationService = geoLocationService;
    }

    public EvaluationResult evaluate(
            BigDecimal amount,
            String location,
            LocalDateTime eventTime,
            User user,
            FraudRuleConfig config,
            long recentTxCountInWindow,
            Transaction previousTransaction,
            BigDecimal userAvgApprovedAmount
    ) {
        return evaluate(amount, location, eventTime, user, config, recentTxCountInWindow,
                previousTransaction, userAvgApprovedAmount, List.of());
    }

    public EvaluationResult evaluate(
            BigDecimal amount,
            String location,
            LocalDateTime eventTime,
            User user,
            FraudRuleConfig config,
            long recentTxCountInWindow,
            Transaction previousTransaction,
            BigDecimal userAvgApprovedAmount,
            List<String> watchlistHits
    ) {
        long startNanos = System.nanoTime();
        int score = 0;
        List<String> rules = new ArrayList<>();

        // 0. WATCHLIST / BLOCKLIST CHECK
        if (watchlistHits != null && !watchlistHits.isEmpty()) {
            score += 85;
            for (String hit : watchlistHits) {
                rules.add("WATCHLIST_HIT (" + hit + ")");
            }
        }

        // 1. AMOUNT RULES
        if (amount.compareTo(config.getCriticalAmountThreshold()) >= 0) {
            score += 50;
            rules.add(String.format(Locale.US, "CRITICAL_AMOUNT ($%.2f >= $%.2f)",
                    amount, config.getCriticalAmountThreshold()));
        } else if (amount.compareTo(config.getHighAmountThreshold()) >= 0) {
            score += 30;
            rules.add(String.format(Locale.US, "HIGH_AMOUNT ($%.2f >= $%.2f)",
                    amount, config.getHighAmountThreshold()));
        }

        if (userAvgApprovedAmount != null
                && userAvgApprovedAmount.compareTo(BigDecimal.ZERO) > 0
                && amount.compareTo(BigDecimal.valueOf(500)) >= 0) {
            BigDecimal spikeLimit = userAvgApprovedAmount.multiply(BigDecimal.valueOf(4.0));
            if (amount.compareTo(spikeLimit) > 0) {
                score += 20;
                rules.add(String.format(Locale.US, "AMOUNT_SPIKE (>4x avg $%.2f)", userAvgApprovedAmount));
            }
        }

        // 2. LOCATION RULES
        String normalizedTxnCountry = geoLocationService.normalizeCountry(location);
        String normalizedHomeCountry = geoLocationService.normalizeCountry(user.getCountry());

        Set<String> highRiskSet = parseHighRiskCountries(config.getHighRiskCountries());
        if (highRiskSet.contains(normalizedTxnCountry)) {
            score += 55;
            rules.add("HIGH_RISK_JURISDICTION (" + location.trim() + ")");
        } else if (!normalizedHomeCountry.isBlank()
                && !normalizedTxnCountry.isBlank()
                && !normalizedTxnCountry.equals(normalizedHomeCountry)) {
            score += config.getForeignLocationRiskPoints();
            rules.add("FOREIGN_LOCATION (home=" + user.getCountry() + ", txn=" + location.trim() + ")");
        }

        // 3. SPEED RULES (VELOCITY BURST & IMPOSSIBLE TRAVEL)
        if (recentTxCountInWindow >= config.getVelocityMaxCount()) {
            score += 45;
            rules.add(String.format(Locale.US, "VELOCITY_BURST (%d txns in %ds)",
                    recentTxCountInWindow + 1, config.getVelocityWindowSeconds()));
        }

        if (previousTransaction != null && previousTransaction.getLocation() != null) {
            String prevCountry = geoLocationService.normalizeCountry(previousTransaction.getLocation());
            if (!prevCountry.equals(normalizedTxnCountry)) {
                double distanceKm = geoLocationService.distanceKm(previousTransaction.getLocation(), location);
                long secondsElapsed = Math.abs(Duration.between(previousTransaction.getTimestamp(), eventTime).getSeconds());
                double hoursElapsed = Math.max(secondsElapsed / 3600.0, 1.0 / 3600.0);
                double impliedSpeedKmh = distanceKm / hoursElapsed;

                if (distanceKm >= 250.0 && secondsElapsed <= 14400 && impliedSpeedKmh > config.getMaxTravelSpeedKmh()) {
                    score += 65;
                    rules.add(String.format(Locale.US, "IMPOSSIBLE_TRAVEL_SPEED (%.0f km in %ds -> %.0f km/h)",
                            distanceKm, secondsElapsed, impliedSpeedKmh));
                }
            }
        }

        int boundedScore = Math.min(100, Math.max(0, score));
        TransactionStatus status;
        if (boundedScore >= config.getFlagRiskThreshold()) {
            status = TransactionStatus.FLAGGED;
        } else if (boundedScore >= config.getReviewRiskThreshold()) {
            status = TransactionStatus.PENDING;
        } else {
            status = TransactionStatus.APPROVED;
        }

        double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0;
        return new EvaluationResult(boundedScore, status, rules, elapsedMs);
    }

    private Set<String> parseHighRiskCountries(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(csv.split(","))
                .map(geoLocationService::normalizeCountry)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toSet());
    }
}
