package com.example.fraud.dto;

import java.util.List;
import java.util.Map;

public record AnalyticsDTO(
        Map<String, Long> statusCounts,
        Map<String, Long> ruleHits,
        List<RiskBucket> riskDistribution,
        List<LocationStat> topLocations
) {
    public record RiskBucket(String label, long count) {}
    public record LocationStat(String location, long totalCount, long flaggedCount) {}
}
