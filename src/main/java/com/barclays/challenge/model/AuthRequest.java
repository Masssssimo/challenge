package com.barclays.challenge.model;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record AuthRequest(
    @NotNull String email,
    @NotNull String password
) {}
