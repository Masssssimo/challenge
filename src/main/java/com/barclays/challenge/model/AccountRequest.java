package com.barclays.challenge.model;

import com.barclays.challenge.entity.AccountType;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record AccountRequest(
    @NotNull String name,
    @NotNull AccountType accountType
) {}
