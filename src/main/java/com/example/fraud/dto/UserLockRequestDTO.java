package com.example.fraud.dto;

public record UserLockRequestDTO(
        boolean locked,
        String reason
) {}
