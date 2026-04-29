package com.barclays.challenge.service;

import com.barclays.challenge.entity.Address;
import com.barclays.challenge.entity.User;
import com.barclays.challenge.exception.ConflictException;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.model.UserResponse;
import com.barclays.challenge.repository.AccountRepository;
import com.barclays.challenge.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private static final String USER_NOT_FOUND = "User not found %s";
    private static final String FORBIDDEN = "Forbidden";
    private static final String HAS_ACCOUNTS = "Cannot delete user with existing bank accounts";
    private static final String EMAIL_IN_USE = "Email already in use";

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public UserResponse createUser(String name,
                                   String email,
                                   String phoneNumber,
                                   Address address,
                                   String password) {

        if (userRepository.existsByEmail(email)) {
            throw new ConflictException(EMAIL_IN_USE);
        }

        var user = User.builder()
                .id(UUID.randomUUID().toString())
                .name(name)
                .email(email)
                .phoneNumber(phoneNumber)
                .password(passwordEncoder.encode(password))
                .address(address)
                .build();

        userRepository.save(user);

        return UserResponse.from(user);
    }

    public UserResponse getUser(String userId, String requesterId) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(String.format(USER_NOT_FOUND, userId)));

        if (!userId.equals(requesterId)) {
            throw new ForbiddenException(FORBIDDEN);
        }

        return UserResponse.from(user);
    }

    public UserResponse updateUser(String userId,
                                   String name,
                                   String phoneNumber,
                                   Address address,
                                   String requesterId) {
        var existing = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(String.format(USER_NOT_FOUND, userId)));

        if (!userId.equals(requesterId)) {
            throw new ForbiddenException(FORBIDDEN);
        }

        var updated = existing.toBuilder()
                .name(name)
                .phoneNumber(phoneNumber)
                .address(address)
                .build();

        userRepository.save(updated);

        return UserResponse.from(updated);
    }

    public void deleteUser(String userId, String requesterId) {
        userRepository.findById(userId).orElseThrow(() -> new NotFoundException(String.format(USER_NOT_FOUND, userId)));

        if (!userId.equals(requesterId)) {
            throw new ForbiddenException(FORBIDDEN);
        }

        if (accountRepository.existsByUserId(userId)) {
            throw new ConflictException(HAS_ACCOUNTS);
        }

        userRepository.deleteById(userId);
    }
}
