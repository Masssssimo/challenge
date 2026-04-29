package com.barclays.challenge.model;

import com.barclays.challenge.entity.Address;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record UserRequest(
    @NotNull String name,
    @NotNull String email,
    @NotNull String phoneNumber,
    @NotNull Address address,
    @NotNull String password
) {}
