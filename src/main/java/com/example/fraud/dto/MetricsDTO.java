package com.example.fraud.dto;

public record MetricsDTO(
        long recordedApiRequests,
        double medianApiLatencyMs,
        double p95ApiLatencyMs,
        double averageApiLatencyMs,
        double averageFraudCheckMs,
        long totalTransactionsEvaluated,
        long flaggedTransactions,
        double flaggedRatePercent
) {}
