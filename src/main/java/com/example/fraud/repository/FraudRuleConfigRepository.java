package com.example.fraud.repository;

import com.example.fraud.model.FraudRuleConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudRuleConfigRepository extends JpaRepository<FraudRuleConfig, Long> {
}
