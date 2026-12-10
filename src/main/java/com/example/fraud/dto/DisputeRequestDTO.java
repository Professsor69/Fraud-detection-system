package com.example.fraud.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DisputeRequestDTO(
        @NotBlank @Size(min = 5, max = 400) String reason
) {}
