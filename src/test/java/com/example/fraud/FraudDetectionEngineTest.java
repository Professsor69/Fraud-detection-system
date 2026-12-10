package com.example.fraud;

import com.example.fraud.model.FraudRuleConfig;
import com.example.fraud.model.Role;
import com.example.fraud.model.Transaction;
import com.example.fraud.model.TransactionStatus;
import com.example.fraud.model.User;
import com.example.fraud.service.FraudDetectionEngine;
import com.example.fraud.service.GeoLocationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class FraudDetectionEngineTest {

    private final GeoLocationService geoService = new GeoLocationService();
    private final FraudDetectionEngine engine = new FraudDetectionEngine(geoService);
    private final FraudRuleConfig config = new FraudRuleConfig();

    private User sampleUser() {
        return new User("alice@example.com", "Alice", "pwd", "USA", Role.ROLE_USER, "Alice Smith");
    }

    @Test
    void normalDomesticTransactionIsApproved() {
        FraudDetectionEngine.EvaluationResult res = engine.evaluate(
                BigDecimal.valueOf(85.00),
                "New York, USA",
                LocalDateTime.now(),
                sampleUser(),
                config,
                0,
                null,
                BigDecimal.valueOf(100.00)
        );

        assertEquals(TransactionStatus.APPROVED, res.status());
        assertEquals(0, res.riskScore());
        assertTrue(res.triggeredRules().isEmpty());
    }

    @Test
    void impossibleTravelSpeedIsFlagged() {
        LocalDateTime now = LocalDateTime.now();
        Transaction prev = new Transaction();
        prev.setLocation("New York, USA");
        prev.setTimestamp(now.minusMinutes(2));

        FraudDetectionEngine.EvaluationResult res = engine.evaluate(
                BigDecimal.valueOf(950.00),
                "Tokyo, Japan",
                now,
                sampleUser(),
                config,
                1,
                prev,
                BigDecimal.valueOf(120.00)
        );

        assertEquals(TransactionStatus.FLAGGED, res.status());
        assertTrue(res.riskScore() >= 60);
        assertTrue(res.triggeredRules().stream().anyMatch(r -> r.startsWith("IMPOSSIBLE_TRAVEL_SPEED")));
    }

    @Test
    void velocityBurstPlusHighAmountIsFlagged() {
        FraudDetectionEngine.EvaluationResult res = engine.evaluate(
                BigDecimal.valueOf(2800.00),
                "USA",
                LocalDateTime.now(),
                sampleUser(),
                config,
                3,
                null,
                BigDecimal.valueOf(150.00)
        );

        assertEquals(TransactionStatus.FLAGGED, res.status());
        assertTrue(res.triggeredRules().stream().anyMatch(r -> r.startsWith("VELOCITY_BURST")));
        assertTrue(res.triggeredRules().stream().anyMatch(r -> r.startsWith("HIGH_AMOUNT")));
    }

    @Test
    void watchlistHitImmediatelyFlagsTransaction() {
        FraudDetectionEngine.EvaluationResult res = engine.evaluate(
                BigDecimal.valueOf(45.00),
                "USA",
                LocalDateTime.now(),
                sampleUser(),
                config,
                0,
                null,
                BigDecimal.valueOf(100.00),
                java.util.List.of("MERCHANT=ShadowCrypto Mixer")
        );

        assertEquals(TransactionStatus.FLAGGED, res.status());
        assertTrue(res.riskScore() >= 85);
        assertTrue(res.triggeredRules().stream().anyMatch(r -> r.startsWith("WATCHLIST_HIT")));
    }
}
