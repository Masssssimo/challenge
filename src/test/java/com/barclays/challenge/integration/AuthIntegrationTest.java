package com.barclays.challenge.integration;

import com.barclays.challenge.model.AuthRequest;
import com.barclays.challenge.model.AuthResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuthIntegrationTest extends AbstractIntegrationTest {

    private static final String EMAIL = "auth@example.com";
    private static final String PASSWORD = "secret";

    @Test
    public void givenValidCredentials_whenLogin_thenReturnsToken() {
        // given
        signupUser(EMAIL, PASSWORD);

        // when
        var response = restTemplate.postForEntity("/v1/auth/login",
                new AuthRequest(EMAIL, PASSWORD), AuthResponse.class);

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().token() != null && !response.getBody().token().isBlank());
    }

    @Test
    public void givenWrongPassword_whenLogin_thenReturnsUnauthorized() {
        // given
        signupUser(EMAIL, PASSWORD);

        // when
        var response = restTemplate.postForEntity("/v1/auth/login",
                new AuthRequest(EMAIL, "wrong-password"), Map.class);

        // then
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    public void givenUnknownUser_whenLogin_thenReturnsUnauthorized() {
        // when
        var response = restTemplate.postForEntity("/v1/auth/login",
                new AuthRequest("nobody@example.com", PASSWORD), Map.class);

        // then
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    public void givenInvalidPayload_whenLogin_thenReturnsBadRequest() {
        // when
        var response = restTemplate.postForEntity("/v1/auth/login",
                Map.of(), Map.class);

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}
