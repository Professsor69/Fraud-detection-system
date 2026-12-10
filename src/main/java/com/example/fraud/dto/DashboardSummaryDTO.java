package com.example.fraud.dto;

import java.math.BigDecimal;

public record DashboardSummaryDTO(
        long totalTransactions,
        long approved,
        long flagged,
        long pending,
        BigDecimal approvedAmount,
        BigDecimal flaggedAmount,
        double averageEvaluationTimeMs,
        double medianApiLatencyMs,
        boolean aesEncryptionEnabled
) {}
