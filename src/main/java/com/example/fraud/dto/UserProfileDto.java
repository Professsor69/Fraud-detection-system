package com.example.fraud.dto;

import com.example.fraud.model.Role;
import com.example.fraud.model.User;
import com.example.fraud.security.AesEncryptionService;

public record UserProfileDto(
        String id,
        String username,
        String fullName,
        String email,
        String country,
        String phoneNumber,
        String maskedAccountNumber,
        Role role,
        boolean accountLocked
) {
    public static UserProfileDto fromUser(User user) {
        return new UserProfileDto(
                user.getId().toString(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getCountry(),
                user.getPhoneNumber(),
                AesEncryptionService.maskSensitive(user.getAccountNumber()),
                user.getRole(),
                user.isAccountLocked()
        );
    }
}
