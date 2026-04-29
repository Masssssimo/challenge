package com.barclays.challenge.unit.service;

import com.barclays.challenge.entity.User;
import com.barclays.challenge.exception.UnauthorizedException;
import com.barclays.challenge.repository.UserRepository;
import com.barclays.challenge.security.JwtUtil;
import com.barclays.challenge.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AuthServiceTest {

    private static final String EMAIL = "foo@bar.com";
    private static final String PASSWORD = "secret";
    private static final String USER_ID = "foo";
    private static final String TOKEN = "tok";

    private UserRepository userRepository;
    private JwtUtil jwtUtil;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    public void setup() {
        userRepository = Mockito.mock(UserRepository.class);
        jwtUtil = Mockito.mock(JwtUtil.class);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, jwtUtil, passwordEncoder);
    }

    @Test
    public void givenValidCredentials_whenAuthenticate_thenReturnsToken() {
        // given
        var user = User.builder()
                .id(USER_ID)
                .email(EMAIL)
                .password(passwordEncoder.encode(PASSWORD))
                .build();
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken(USER_ID)).thenReturn(TOKEN);

        // when
        var resp = authService.authenticate(EMAIL, PASSWORD);

        // then
        assertNotNull(resp);
        assertEquals(TOKEN, resp.token());
        verify(jwtUtil).generateToken(USER_ID);
    }

    @Test
    public void givenUnknownUser_whenAuthenticate_thenThrowsUnauthorized() {
        // given
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        // when / then
        assertThrows(UnauthorizedException.class, () -> authService.authenticate(EMAIL, PASSWORD));
        verify(jwtUtil, never()).generateToken(any());
    }

    @Test
    public void givenWrongPassword_whenAuthenticate_thenThrowsUnauthorized() {
        // given
        var user = User.builder()
                .id(USER_ID)
                .email(EMAIL)
                .password(passwordEncoder.encode("real-password"))
                .build();
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        // when / then
        assertThrows(UnauthorizedException.class, () -> authService.authenticate(EMAIL, "wrong-password"));
        verify(jwtUtil, never()).generateToken(any());
    }
}
