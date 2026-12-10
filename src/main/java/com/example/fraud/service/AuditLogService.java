package com.example.fraud.service;

import com.example.fraud.dto.AuditLogDTO;
import com.example.fraud.model.AuditLog;
import com.example.fraud.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(String actorEmail, String actorRole, String action,
                       String targetType, String targetId, String details, String ipAddress) {
        AuditLog log = new AuditLog(
                actorEmail != null ? actorEmail : "system",
                actorRole != null ? actorRole : "SYSTEM",
                action,
                targetType,
                targetId,
                details,
                ipAddress != null ? ipAddress : "127.0.0.1"
        );
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDTO> getRecentLogs(String action, String actor) {
        List<AuditLog> logs;
        if (action != null && !action.isBlank()) {
            logs = auditLogRepository.findTop100ByActionOrderByTimestampDesc(action.trim());
        } else if (actor != null && !actor.isBlank()) {
            logs = auditLogRepository.findTop100ByActorEmailContainingIgnoreCaseOrderByTimestampDesc(actor.trim());
        } else {
            logs = auditLogRepository.findTop100ByOrderByTimestampDesc();
        }
        return logs.stream().map(AuditLogDTO::fromEntity).toList();
    }
}
