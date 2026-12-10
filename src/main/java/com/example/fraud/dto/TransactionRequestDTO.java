package com.example.fraud.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TransactionRequestDTO(
        @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than zero") Double amount,
        @NotBlank(message = "Location is required") String location,
        String currency,
        String merchantName,
        String cardNumber,
        String accountNumber
) {}
