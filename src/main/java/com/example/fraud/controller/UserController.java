package com.example.fraud.controller;

import com.example.fraud.dto.ProfileUpdateRequest;
import com.example.fraud.dto.UserProfileDto;
import com.example.fraud.model.User;
import com.example.fraud.repository.UserRepository;
import com.example.fraud.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            @Valid @RequestBody ProfileUpdateRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!user.getUsername().equals(request.username().trim())
                && userRepository.existsByUsername(request.username().trim())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username is already taken"));
        }

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Current password is incorrect"));
            }
            if (request.newPassword().length() < 6) {
                return ResponseEntity.badRequest().body(Map.of("error", "New password must be at least 6 characters"));
            }
            user.setPassword(passwordEncoder.encode(request.newPassword()));
        }

        user.setUsername(request.username().trim());
        user.setFullName(request.fullName().trim());
        user.setPhoneNumber(request.phoneNumber());
        user.setCountry(request.country().trim());
        if (request.accountNumber() != null && !request.accountNumber().isBlank()) {
            user.setAccountNumber(request.accountNumber().trim());
        }

        User saved = userRepository.save(user);

        auditLogService.record(
                saved.getEmail(),
                saved.getRole().name(),
                "PROFILE_UPDATED",
                "USER",
                String.valueOf(saved.getId()),
                "Updated profile metadata (country=" + saved.getCountry() + ")",
                httpRequest.getRemoteAddr()
        );

        return ResponseEntity.ok(UserProfileDto.fromUser(saved));
    }
}
