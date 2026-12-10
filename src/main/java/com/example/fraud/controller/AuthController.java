package com.example.fraud.controller;

import com.example.fraud.dto.RegisterRequest;
import com.example.fraud.dto.UserProfileDto;
import com.example.fraud.model.Role;
import com.example.fraud.model.User;
import com.example.fraud.repository.UserRepository;
import com.example.fraud.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest request,
                                          HttpServletRequest httpRequest) {
        if (userRepository.existsByUsername(request.username())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username is already taken!"));
        }
        if (userRepository.existsByEmail(request.email())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is already in use!"));
        }

        User user = new User(
                request.email().trim(),
                request.username().trim(),
                passwordEncoder.encode(request.password()),
                request.country().trim(),
                Role.ROLE_USER,
                request.fullName() != null && !request.fullName().isBlank()
                        ? request.fullName().trim() : request.username().trim()
        );
        user.setPhoneNumber(request.phoneNumber());
        user.setAccountNumber(request.accountNumber() != null && !request.accountNumber().isBlank()
                ? request.accountNumber().trim()
                : "ACC-" + (1000 + (Math.abs(request.email().hashCode()) % 9000)) + "-8801");

        User saved = userRepository.save(user);

        auditLogService.record(
                saved.getEmail(),
                saved.getRole().name(),
                "USER_REGISTERED",
                "USER",
                String.valueOf(saved.getId()),
                "Registered new user in country=" + saved.getCountry(),
                httpRequest.getRemoteAddr()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(UserProfileDto.fromUser(saved));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Not authenticated"));
        }
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(UserProfileDto.fromUser(user));
    }
}
