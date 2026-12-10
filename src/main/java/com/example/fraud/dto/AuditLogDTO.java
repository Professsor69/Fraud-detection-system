package com.example.fraud.dto;

import com.example.fraud.model.AuditLog;

import java.time.LocalDateTime;

public record AuditLogDTO(
        Long id,
        String actorEmail,
        String actorRole,
        String action,
        String targetType,
        String targetId,
        String details,
        String ipAddress,
        LocalDateTime timestamp
) {
    public static AuditLogDTO fromEntity(AuditLog log) {
        return new AuditLogDTO(
                log.getId(),
                log.getActorEmail(),
                log.getActorRole(),
                log.getAction(),
                log.getTargetType(),
                log.getTargetId(),
                log.getDetails(),
                log.getIpAddress(),
                log.getTimestamp()
        );
    }
}
