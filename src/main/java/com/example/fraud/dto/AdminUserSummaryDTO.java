package com.example.fraud.dto;

import com.example.fraud.model.Role;

import java.time.LocalDateTime;

public record AdminUserSummaryDTO(
        Long id,
        String username,
        String fullName,
        String email,
        String country,
        Role role,
        boolean accountLocked,
        String lockReason,
        long transactionCount,
        long flaggedCount,
        LocalDateTime createdAt
) {}
