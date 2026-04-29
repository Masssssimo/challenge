package com.barclays.challenge.integration;

import com.barclays.challenge.entity.AccountType;
import com.barclays.challenge.model.AccountRequest;
import com.barclays.challenge.model.AccountResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class AccountIntegrationTest extends AbstractIntegrationTest {

    private static final String EMAIL = "owner@example.com";
    private static final String OTHER_EMAIL = "other@example.com";
    private static final String PASSWORD = "secret";

    @Test
    public void givenAuthenticatedUser_whenCreateAccount_thenReturnsCreated() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Main", AccountType.CURRENT), session.token()),
                AccountResponse.class);

        // then
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().accountNumber());
        assertEquals("Main", response.getBody().name());
        assertEquals(AccountType.CURRENT, response.getBody().accountType());
        assertEquals(0, BigDecimal.ZERO.compareTo(response.getBody().balance()));
    }

    @Test
    public void givenInvalidPayload_whenCreateAccount_thenReturnsBadRequest() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(Map.of(), session.token()), Map.class);

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void givenExistingType_whenCreateSecondAccountOfSameType_thenReturnsConflict() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("First", AccountType.CURRENT), session.token()),
                AccountResponse.class);

        // when
        var response = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Second", AccountType.CURRENT), session.token()),
                Map.class);

        // then
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    public void givenMultipleAccounts_whenListAccounts_thenReturnsOnlyOwnAccounts() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bob = signupAndLogin(OTHER_EMAIL, PASSWORD);
        restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Alice CURRENT", AccountType.CURRENT), alice.token()),
                AccountResponse.class);
        restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Alice ISA", AccountType.ISA), alice.token()),
                AccountResponse.class);
        restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Bob CURRENT", AccountType.CURRENT), bob.token()),
                AccountResponse.class);

        // when
        var response = restTemplate.exchange("/v1/accounts", HttpMethod.GET,
                authedRequest(alice.token()),
                new ParameterizedTypeReference<List<AccountResponse>>() {});

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().size());
    }

    @Test
    public void givenOwnedAccount_whenGetAccount_thenReturnsOk() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        var created = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Main", AccountType.CURRENT), session.token()),
                AccountResponse.class).getBody();

        // when
        var response = restTemplate.exchange("/v1/accounts/" + created.accountNumber(),
                HttpMethod.GET, authedRequest(session.token()), AccountResponse.class);

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(created.accountNumber(), response.getBody().accountNumber());
    }

    @Test
    public void givenOtherUsersAccount_whenGetAccount_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bob = signupAndLogin(OTHER_EMAIL, PASSWORD);
        var bobsAccount = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Bob's", AccountType.CURRENT), bob.token()),
                AccountResponse.class).getBody();

        // when
        var response = restTemplate.exchange("/v1/accounts/" + bobsAccount.accountNumber(),
                HttpMethod.GET, authedRequest(alice.token()), Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenMissingAccount_whenGetAccount_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/accounts/" + UUID.randomUUID(),
                HttpMethod.GET, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenOwnedAccount_whenUpdateAccount_thenReturnsOk() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        var created = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Original", AccountType.CURRENT), session.token()),
                AccountResponse.class).getBody();

        // when
        var response = restTemplate.exchange("/v1/accounts/" + created.accountNumber(),
                HttpMethod.PATCH,
                authedRequest(new AccountRequest("Renamed", AccountType.CURRENT), session.token()),
                AccountResponse.class);

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Renamed", response.getBody().name());
    }

    @Test
    public void givenOwnedAccount_whenDeleteAccount_thenReturnsNoContent() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        var created = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Main", AccountType.CURRENT), session.token()),
                AccountResponse.class).getBody();

        // when
        var response = restTemplate.exchange("/v1/accounts/" + created.accountNumber(),
                HttpMethod.DELETE, authedRequest(session.token()), Void.class);

        // then
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    }

    @Test
    public void givenNoAuthHeader_whenListAccounts_thenReturnsUnauthorized() {
        // when
        var response = restTemplate.getForEntity("/v1/accounts", Map.class);

        // then
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    public void givenOtherUsersAccount_whenUpdateAccount_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bob = signupAndLogin(OTHER_EMAIL, PASSWORD);
        var bobsAccount = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Bob's", AccountType.CURRENT), bob.token()),
                AccountResponse.class).getBody();

        // when
        var response = restTemplate.exchange("/v1/accounts/" + bobsAccount.accountNumber(),
                HttpMethod.PATCH,
                authedRequest(new AccountRequest("Hijacked", AccountType.CURRENT), alice.token()),
                Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenMissingAccount_whenUpdateAccount_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/accounts/" + UUID.randomUUID(),
                HttpMethod.PATCH,
                authedRequest(new AccountRequest("Whatever", AccountType.CURRENT), session.token()),
                Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenInvalidPayload_whenUpdateAccount_thenReturnsBadRequest() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        var created = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Main", AccountType.CURRENT), session.token()),
                AccountResponse.class).getBody();

        // when
        var response = restTemplate.exchange("/v1/accounts/" + created.accountNumber(),
                HttpMethod.PATCH, authedRequest(Map.of(), session.token()), Map.class);

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void givenOtherUsersAccount_whenDeleteAccount_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bob = signupAndLogin(OTHER_EMAIL, PASSWORD);
        var bobsAccount = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Bob's", AccountType.CURRENT), bob.token()),
                AccountResponse.class).getBody();

        // when
        var response = restTemplate.exchange("/v1/accounts/" + bobsAccount.accountNumber(),
                HttpMethod.DELETE, authedRequest(alice.token()), Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenMissingAccount_whenDeleteAccount_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange("/v1/accounts/" + UUID.randomUUID(),
                HttpMethod.DELETE, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
