package com.barclays.challenge.model;

import com.barclays.challenge.entity.Address;
import com.barclays.challenge.entity.User;

public record UserResponse(
    String id,
    String name,
    String email,
    String phoneNumber,
    Address address
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getAddress()
        );
    }
}
