package com.barclays.challenge.service;

import com.barclays.challenge.model.AuthResponse;
import com.barclays.challenge.exception.UnauthorizedException;
import com.barclays.challenge.repository.UserRepository;
import com.barclays.challenge.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    private static final String INVALID_CREDENTIALS = "Invalid credentials";

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    public AuthResponse authenticate(String email, String password) {
        var authenticatedUser = userRepository.findByEmail(email)
                .filter(user -> passwordEncoder.matches(password, user.getPassword()))
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));

        return new AuthResponse(jwtUtil.generateToken(authenticatedUser.getId()));
    }
}
