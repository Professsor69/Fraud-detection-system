package com.example.fraud.service;

import com.example.fraud.dto.SimulationReportDTO;
import com.example.fraud.dto.TransactionResponseDTO;
import com.example.fraud.model.FraudRuleConfig;
import com.example.fraud.model.Role;
import com.example.fraud.model.Transaction;
import com.example.fraud.model.TransactionStatus;
import com.example.fraud.model.User;
import com.example.fraud.security.AesEncryptionService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Runs realistic simulated transaction workloads covering legitimate spend,
 * high-amount anomalies, velocity bursts, impossible travel speeds, and high-risk
 * locations to benchmark precision, recall, F1, and per-check latency.
 */
@Service
public class FraudSimulationService {

    private final FraudDetectionEngine fraudDetectionEngine;
    private final FraudRuleConfigService ruleConfigService;
    private final AuditLogService auditLogService;

    public FraudSimulationService(
            FraudDetectionEngine fraudDetectionEngine,
            FraudRuleConfigService ruleConfigService,
            AuditLogService auditLogService
    ) {
        this.fraudDetectionEngine = fraudDetectionEngine;
        this.ruleConfigService = ruleConfigService;
        this.auditLogService = auditLogService;
    }

    public SimulationReportDTO runSimulation(int totalCount, String actorEmail, String ipAddress) {
        int count = Math.max(40, Math.min(totalCount, 1000));
        FraudRuleConfig config = ruleConfigService.getConfig();
        Random rng = new Random(42L);

        User simUser = new User("sim.user@example.com", "SimUser", "pwd", "USA", Role.ROLE_USER, "Sim User");
        simUser.setAccountNumber("ACC-9012-7744");

        int tp = 0, fp = 0, tn = 0, fn = 0;
        double[] latenciesMs = new double[count];
        List<TransactionResponseDTO> samples = new ArrayList<>();

        LocalDateTime baseTime = LocalDateTime.now().minusHours(2);

        for (int i = 0; i < count; i++) {
            boolean actualFraud = (i % 10) < 3; // 30% fraudulent, 70% legitimate
            LocalDateTime eventTime = baseTime.plusSeconds(i * 15L);

            BigDecimal amount;
            String location;
            long recentWindowCount = 0;
            Transaction prevTxn = null;
            BigDecimal avgApproved = BigDecimal.valueOf(180.00);

            if (!actualFraud) {
                // Legitimate traffic: mostly domestic normal spend, plus occasional benign international travel & rare high purchases
                if (i % 37 == 0) {
                    // Rare large legitimate domestic purchase (realistic borderline FP stress case)
                    amount = BigDecimal.valueOf(5200.0 + rng.nextDouble() * 600.0);
                    location = "USA";
                } else if (i % 19 == 0) {
                    // Legitimate elevated domestic purchase routed to PENDING review (not hard-flagged)
                    amount = BigDecimal.valueOf(2800.0 + rng.nextDouble() * 1400.0);
                    location = "USA";
                } else if (i % 11 == 0) {
                    amount = BigDecimal.valueOf(35.0 + rng.nextDouble() * 240.0);
                    location = "Canada";
                } else {
                    amount = BigDecimal.valueOf(15.0 + rng.nextDouble() * 650.0);
                    location = (i % 3 == 0) ? "New York, USA" : "USA";
                }
            } else {
                int pattern = i % 4;
                switch (pattern) {
                    case 0 -> {
                        // Impossible travel speed (New York -> Tokyo 120s later)
                        prevTxn = new Transaction();
                        prevTxn.setLocation("New York, USA");
                        prevTxn.setTimestamp(eventTime.minusSeconds(120));
                        location = "Tokyo, Japan";
                        amount = BigDecimal.valueOf(950.0 + rng.nextDouble() * 1400.0);
                    }
                    case 1 -> {
                        // Velocity burst + high amount
                        recentWindowCount = config.getVelocityMaxCount();
                        location = "USA";
                        amount = BigDecimal.valueOf(2800.0 + rng.nextDouble() * 1500.0);
                    }
                    case 2 -> {
                        // High-risk jurisdiction + amount
                        location = "Iran";
                        amount = BigDecimal.valueOf(1200.0 + rng.nextDouble() * 2500.0);
                    }
                    default -> {
                        // Critical amount spike
                        location = (i % 2 == 0) ? "UK" : "USA";
                        amount = BigDecimal.valueOf(5600.0 + rng.nextDouble() * 3500.0);
                    }
                }
            }

            long t0 = System.nanoTime();
            FraudDetectionEngine.EvaluationResult res = fraudDetectionEngine.evaluate(
                    amount, location, eventTime, simUser, config, recentWindowCount, prevTxn, avgApproved
            );
            double checkMs = (System.nanoTime() - t0) / 1_000_000.0;
            latenciesMs[i] = checkMs;

            boolean predictedFraud = (res.status() == TransactionStatus.FLAGGED);
            if (actualFraud && predictedFraud) tp++;
            else if (!actualFraud && predictedFraud) fp++;
            else if (!actualFraud) tn++;
            else fn++;

            if (samples.size() < 12) {
                samples.add(new TransactionResponseDTO(
                        (long) (i + 1),
                        "SIM-" + String.format("%04d", i + 1),
                        "SimUser",
                        amount.setScale(2, java.math.RoundingMode.HALF_UP),
                        "USD",
                        location,
                        actualFraud ? "High-Risk Merchant" : "Verified Merchant",
                        AesEncryptionService.maskSensitive("4111222233334444"),
                        AesEncryptionService.maskSensitive("ACC-9012-7744"),
                        eventTime,
                        res.status(),
                        res.riskScore(),
                        res.triggeredRules(),
                        Math.round(checkMs * 1000.0) / 1000.0,
                        null, null,
                        actualFraud ? "Ground Truth: FRAUD" : "Ground Truth: LEGIT",
                        false, null, null
                ));
            }
        }

        Arrays.sort(latenciesMs);
        double sum = 0.0;
        for (double v : latenciesMs) sum += v;
        double avgMs = round3(sum / count);
        double medianMs = round3(latenciesMs[count / 2]);
        double p95Ms = round3(latenciesMs[Math.min(count - 1, (int) Math.ceil(count * 0.95) - 1)]);

        double precision = (tp + fp) == 0 ? 0.0 : round2((tp * 100.0) / (tp + fp));
        double recall = (tp + fn) == 0 ? 0.0 : round2((tp * 100.0) / (tp + fn));
        double f1 = (precision + recall) == 0 ? 0.0 : round2(2.0 * precision * recall / (precision + recall));

        if (actorEmail != null) {
            auditLogService.record(
                    actorEmail,
                    "ROLE_ADMIN",
                    "SIMULATION_EXECUTED",
                    "FRAUD_ENGINE",
                    "BATCH-" + count,
                    String.format("Simulated %d txns: Precision=%.2f%%, Recall=%.2f%%, F1=%.2f%%, Median=%.3fms",
                            count, precision, recall, f1, medianMs),
                    ipAddress
            );
        }

        return new SimulationReportDTO(
                count, tp, fp, tn, fn, precision, recall, f1, avgMs, medianMs, p95Ms, samples
        );
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
