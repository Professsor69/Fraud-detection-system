package com.example.fraud.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "fraud_rule_config")
@Getter
@Setter
@NoArgsConstructor
public class FraudRuleConfig {

    @Id
    private Long id = 1L;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal highAmountThreshold = BigDecimal.valueOf(2500.00);

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal criticalAmountThreshold = BigDecimal.valueOf(5000.00);

    @Column(nullable = false)
    private int velocityWindowSeconds = 120;

    @Column(nullable = false)
    private int velocityMaxCount = 3;

    @Column(nullable = false)
    private double maxTravelSpeedKmh = 900.0;

    @Column(nullable = false)
    private int foreignLocationRiskPoints = 35;

    @Column(nullable = false)
    private int reviewRiskThreshold = 35;

    @Column(nullable = false)
    private int flagRiskThreshold = 60;

    @Column(nullable = false, length = 500)
    private String highRiskCountries = "North Korea,Iran,Syria,Somalia,Yemen";

    private String updatedBy;
    private LocalDateTime updatedAt;
}
