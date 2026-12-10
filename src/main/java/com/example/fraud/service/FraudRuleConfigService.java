package com.example.fraud.service;

import com.example.fraud.dto.FraudRuleConfigDTO;
import com.example.fraud.model.FraudRuleConfig;
import com.example.fraud.repository.FraudRuleConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class FraudRuleConfigService {

    private static final long DEFAULT_CONFIG_ID = 1L;

    private final FraudRuleConfigRepository repository;
    private final AuditLogService auditLogService;
    private volatile FraudRuleConfig cachedConfig;

    public FraudRuleConfigService(FraudRuleConfigRepository repository, AuditLogService auditLogService) {
        this.repository = repository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public FraudRuleConfig getConfig() {
        FraudRuleConfig current = cachedConfig;
        if (current != null) {
            return current;
        }
        FraudRuleConfig config = repository.findById(DEFAULT_CONFIG_ID).orElseGet(() -> {
            FraudRuleConfig defaults = new FraudRuleConfig();
            defaults.setId(DEFAULT_CONFIG_ID);
            defaults.setUpdatedBy("system");
            defaults.setUpdatedAt(LocalDateTime.now());
            return repository.save(defaults);
        });
        cachedConfig = config;
        return config;
    }

    @Transactional
    public FraudRuleConfigDTO updateConfig(FraudRuleConfigDTO dto, String adminEmail, String ipAddress) {
        FraudRuleConfig config = getConfig();
        config.setHighAmountThreshold(dto.highAmountThreshold());
        config.setCriticalAmountThreshold(dto.criticalAmountThreshold());
        config.setVelocityWindowSeconds(dto.velocityWindowSeconds());
        config.setVelocityMaxCount(dto.velocityMaxCount());
        config.setMaxTravelSpeedKmh(dto.maxTravelSpeedKmh());
        config.setForeignLocationRiskPoints(dto.foreignLocationRiskPoints());
        config.setReviewRiskThreshold(dto.reviewRiskThreshold());
        config.setFlagRiskThreshold(dto.flagRiskThreshold());
        if (dto.highRiskCountries() != null) {
            config.setHighRiskCountries(dto.highRiskCountries());
        }
        config.setUpdatedBy(adminEmail);
        config.setUpdatedAt(LocalDateTime.now());

        FraudRuleConfig saved = repository.save(config);
        cachedConfig = saved;

        auditLogService.record(
                adminEmail,
                "ROLE_ADMIN",
                "RULE_CONFIG_UPDATED",
                "FRAUD_RULE_CONFIG",
                String.valueOf(saved.getId()),
                String.format("Updated thresholds: high=$%s, critical=$%s, velocity=%d/%ds, maxSpeed=%.0f km/h, flagScore=%d",
                        saved.getHighAmountThreshold(), saved.getCriticalAmountThreshold(),
                        saved.getVelocityMaxCount(), saved.getVelocityWindowSeconds(),
                        saved.getMaxTravelSpeedKmh(), saved.getFlagRiskThreshold()),
                ipAddress
        );
        return FraudRuleConfigDTO.fromEntity(saved);
    }
}
