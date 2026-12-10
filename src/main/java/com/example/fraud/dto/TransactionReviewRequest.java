package com.example.fraud.dto;

import com.example.fraud.model.TransactionStatus;
import jakarta.validation.constraints.NotNull;

public record TransactionReviewRequest(
        @NotNull TransactionStatus status,
        String notes
) {}
