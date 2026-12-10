package com.example.fraud.repository;

import com.example.fraud.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByTimestampDesc();
    List<AuditLog> findTop100ByActionOrderByTimestampDesc(String action);
    List<AuditLog> findTop100ByActorEmailContainingIgnoreCaseOrderByTimestampDesc(String actorEmail);
}
