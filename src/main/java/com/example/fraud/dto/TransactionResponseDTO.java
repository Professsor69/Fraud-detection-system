package com.example.fraud.dto;

import com.example.fraud.model.Transaction;
import com.example.fraud.model.TransactionStatus;
import com.example.fraud.security.AesEncryptionService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public record TransactionResponseDTO(
        Long id,
        String transactionRef,
        String username,
        BigDecimal amount,
        String currency,
        String location,
        String merchantName,
        String maskedCardNumber,
        String maskedAccountNumber,
        LocalDateTime timestamp,
        TransactionStatus status,
        int riskScore,
        List<String> triggeredRules,
        double evaluationTimeMs,
        String reviewedBy,
        LocalDateTime reviewedAt,
        String reviewNotes,
        boolean disputed,
        String disputeReason,
        LocalDateTime disputedAt
) {
    public static TransactionResponseDTO fromEntity(Transaction txn) {
        List<String> rules = (txn.getTriggeredRules() == null || txn.getTriggeredRules().isBlank())
                ? List.of()
                : Arrays.stream(txn.getTriggeredRules().split(";"))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList();

        return new TransactionResponseDTO(
                txn.getId(),
                txn.getTransactionRef(),
                txn.getUsername(),
                txn.getAmount(),
                txn.getCurrency(),
                txn.getLocation(),
                txn.getMerchantName(),
                AesEncryptionService.maskSensitive(txn.getCardNumber()),
                AesEncryptionService.maskSensitive(txn.getAccountNumber()),
                txn.getTimestamp(),
                txn.getStatus(),
                txn.getRiskScore(),
                rules,
                Math.round(txn.getEvaluationTimeMs() * 100.0) / 100.0,
                txn.getReviewedBy(),
                txn.getReviewedAt(),
                txn.getReviewNotes(),
                txn.isDisputed(),
                txn.getDisputeReason(),
                txn.getDisputedAt()
        );
    }
}
