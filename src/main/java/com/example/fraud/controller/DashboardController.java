package com.example.fraud.controller;

import com.example.fraud.dto.DashboardSummaryDTO;
import com.example.fraud.dto.MetricsDTO;
import com.example.fraud.model.Role;
import com.example.fraud.model.User;
import com.example.fraud.repository.UserRepository;
import com.example.fraud.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final TransactionService transactionService;
    private final UserRepository userRepository;

    public DashboardController(TransactionService transactionService, UserRepository userRepository) {
        this.transactionService = transactionService;
        this.userRepository = userRepository;
    }

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryDTO> getDashboardSummary(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        DashboardSummaryDTO summary = (user.getRole() == Role.ROLE_ADMIN)
                ? transactionService.getGlobalSummaryStats()
                : transactionService.getUserSummaryStats(user);
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/metrics")
    public ResponseEntity<MetricsDTO> getMetrics() {
        return ResponseEntity.ok(transactionService.getMetrics());
    }
}
