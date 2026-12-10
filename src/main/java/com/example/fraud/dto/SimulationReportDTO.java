package com.example.fraud.dto;

import java.util.List;

public record SimulationReportDTO(
        int totalSimulated,
        int truePositives,
        int falsePositives,
        int trueNegatives,
        int falseNegatives,
        double precisionPercent,
        double recallPercent,
        double f1Percent,
        double averageCheckLatencyMs,
        double medianCheckLatencyMs,
        double p95CheckLatencyMs,
        List<TransactionResponseDTO> sampleTransactions
) {}
