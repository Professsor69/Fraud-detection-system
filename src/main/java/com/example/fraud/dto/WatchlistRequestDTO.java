package com.example.fraud.dto;

import com.example.fraud.model.WatchlistType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record WatchlistRequestDTO(
        @NotNull WatchlistType entryType,
        @NotBlank String matchValue,
        @NotBlank String reason
) {}
