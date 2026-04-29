package com.barclays.challenge.model;

import com.barclays.challenge.entity.TransactionType;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record TransactionRequest(
    @NotNull BigDecimal amount,
    String currency,
    @NotNull TransactionType type,
    String reference
) {}
