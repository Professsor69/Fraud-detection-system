package com.example.fraud.dto;

import com.example.fraud.model.FraudRuleConfig;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FraudRuleConfigDTO(
        @NotNull @DecimalMin("10.00") BigDecimal highAmountThreshold,
        @NotNull @DecimalMin("50.00") BigDecimal criticalAmountThreshold,
        @Min(10) @Max(3600) int velocityWindowSeconds,
        @Min(2) @Max(50) int velocityMaxCount,
        @Min(100) @Max(5000) double maxTravelSpeedKmh,
        @Min(0) @Max(100) int foreignLocationRiskPoints,
        @Min(10) @Max(95) int reviewRiskThreshold,
        @Min(20) @Max(100) int flagRiskThreshold,
        String highRiskCountries,
        String updatedBy,
        LocalDateTime updatedAt
) {
    public static FraudRuleConfigDTO fromEntity(FraudRuleConfig cfg) {
        return new FraudRuleConfigDTO(
                cfg.getHighAmountThreshold(),
                cfg.getCriticalAmountThreshold(),
                cfg.getVelocityWindowSeconds(),
                cfg.getVelocityMaxCount(),
                cfg.getMaxTravelSpeedKmh(),
                cfg.getForeignLocationRiskPoints(),
                cfg.getReviewRiskThreshold(),
                cfg.getFlagRiskThreshold(),
                cfg.getHighRiskCountries(),
                cfg.getUpdatedBy(),
                cfg.getUpdatedAt()
        );
    }
}
