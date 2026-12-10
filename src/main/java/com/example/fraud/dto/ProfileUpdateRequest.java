package com.example.fraud.dto;

import jakarta.validation.constraints.NotBlank;

public record ProfileUpdateRequest(
        @NotBlank String username,
        @NotBlank String fullName,
        String phoneNumber,
        @NotBlank String country,
        String accountNumber,
        String currentPassword,
        String newPassword
) {}
