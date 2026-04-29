package com.barclays.challenge.integration;

import com.barclays.challenge.entity.AccountType;
import com.barclays.challenge.model.AccountRequest;
import com.barclays.challenge.model.AccountResponse;
import com.barclays.challenge.model.UserRequest;
import com.barclays.challenge.model.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class UserIntegrationTest extends AbstractIntegrationTest {

    private static final String EMAIL = "user@example.com";
    private static final String OTHER_EMAIL = "other@example.com";
    private static final String PASSWORD = "secret";
    private static final String NAME = "Test User";

    @Test
    public void givenValidPayload_whenCreateUser_thenReturnsCreated() {
        // when
        var response = restTemplate.postForEntity("/v1/users",
                new UserRequest(NAME, EMAIL, "+44 7700 900000", DEFAULT_ADDRESS, PASSWORD),
                UserResponse.class);

        // then
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().id());
        assertEquals(EMAIL, response.getBody().email());
    }

    @Test
    public void givenInvalidPayload_whenCreateUser_thenReturnsBadRequest() {
        // when
        var response = restTemplate.postForEntity("/v1/users", Map.of(), Map.class);

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void givenExistingEmail_whenCreateUser_thenReturnsConflict() {
        // given
        signupUser(EMAIL, PASSWORD);

        // when
        var response = restTemplate.postForEntity("/v1/users",
                new UserRequest(NAME, EMAIL, "+44 7700 900000", DEFAULT_ADDRESS, PASSWORD),
                Map.class);

        // then
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    public void givenAuthenticatedUser_whenGetSelf_thenReturnsOk() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/" + session.userId(),
                HttpMethod.GET, authedRequest(session.token()), UserResponse.class);

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(EMAIL, response.getBody().email());
    }

    @Test
    public void givenAuthenticatedUser_whenGetOtherUser_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bob = signupAndLogin(OTHER_EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/" + bob.userId(),
                HttpMethod.GET, authedRequest(alice.token()), Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenAuthenticatedUser_whenGetMissingUser_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/missing-id",
                HttpMethod.GET, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenAuthenticatedUser_whenUpdateSelf_thenReturnsOk() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        var updateRequest = new UserRequest("Updated Name", EMAIL, "+44 7700 900111",
                DEFAULT_ADDRESS, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/" + session.userId(),
                HttpMethod.PATCH, authedRequest(updateRequest, session.token()), UserResponse.class);

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Updated Name", response.getBody().name());
        assertEquals("+44 7700 900111", response.getBody().phoneNumber());
    }

    @Test
    public void givenOwnerAndNoAccounts_whenDeleteSelf_thenReturnsNoContent() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/" + session.userId(),
                HttpMethod.DELETE, authedRequest(session.token()), Void.class);

        // then
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    }

    @Test
    public void givenUserWithAccounts_whenDeleteSelf_thenReturnsConflict() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Main", AccountType.CURRENT), session.token()),
                AccountResponse.class);

        // when
        var response = restTemplate.exchange("/v1/users/" + session.userId(),
                HttpMethod.DELETE, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    public void givenNoAuthHeader_whenGetUser_thenReturnsUnauthorized() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.getForEntity("/v1/users/" + session.userId(), Map.class);

        // then
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    public void givenAuthenticatedUser_whenUpdateOtherUser_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bob = signupAndLogin(OTHER_EMAIL, PASSWORD);
        var update = new UserRequest("Hijacked", OTHER_EMAIL, "+44 7700 900000",
                DEFAULT_ADDRESS, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/" + bob.userId(),
                HttpMethod.PATCH, authedRequest(update, alice.token()), Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenAuthenticatedUser_whenUpdateMissingUser_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        var update = new UserRequest("X", EMAIL, "+44 7700 900000", DEFAULT_ADDRESS, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/missing-id",
                HttpMethod.PATCH, authedRequest(update, session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenInvalidPayload_whenUpdateUser_thenReturnsBadRequest() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/" + session.userId(),
                HttpMethod.PATCH, authedRequest(Map.of(), session.token()), Map.class);

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void givenAuthenticatedUser_whenDeleteOtherUser_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bob = signupAndLogin(OTHER_EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/" + bob.userId(),
                HttpMethod.DELETE, authedRequest(alice.token()), Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenAuthenticatedUser_whenDeleteMissingUser_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/users/missing-id",
                HttpMethod.DELETE, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
