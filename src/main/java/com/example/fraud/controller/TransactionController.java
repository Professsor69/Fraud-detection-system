package com.example.fraud.controller;

import com.example.fraud.dto.DisputeRequestDTO;
import com.example.fraud.dto.TransactionRequestDTO;
import com.example.fraud.dto.TransactionResponseDTO;
import com.example.fraud.model.User;
import com.example.fraud.repository.UserRepository;
import com.example.fraud.service.TransactionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final UserRepository userRepository;

    public TransactionController(TransactionService transactionService, UserRepository userRepository) {
        this.transactionService = transactionService;
        this.userRepository = userRepository;
    }

    @GetMapping("/my-history")
    public ResponseEntity<List<TransactionResponseDTO>> getMyHistory(Authentication authentication) {
        User user = findUserByAuth(authentication);
        return ResponseEntity.ok(transactionService.findTransactionsByUser(user));
    }

    @PostMapping("/request")
    public ResponseEntity<TransactionResponseDTO> requestTransaction(
            @Valid @RequestBody TransactionRequestDTO request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        User user = findUserByAuth(authentication);
        TransactionResponseDTO created = transactionService.createAndEvaluateTransaction(
                request, user, httpRequest.getRemoteAddr()
        );
        return ResponseEntity.ok(created);
    }

    @PostMapping("/{id}/dispute")
    public ResponseEntity<TransactionResponseDTO> disputeTransaction(
            @PathVariable Long id,
            @Valid @RequestBody DisputeRequestDTO request,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        User user = findUserByAuth(authentication);
        return ResponseEntity.ok(transactionService.disputeTransaction(
                id, user, request.reason(), httpRequest.getRemoteAddr()
        ));
    }

    private User findUserByAuth(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
    }
}
