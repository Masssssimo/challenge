package com.barclays.challenge.integration;

import com.barclays.challenge.entity.AccountType;
import com.barclays.challenge.entity.TransactionType;
import com.barclays.challenge.model.AccountRequest;
import com.barclays.challenge.model.AccountResponse;
import com.barclays.challenge.model.TransactionRequest;
import com.barclays.challenge.model.TransactionResponse;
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

public class TransactionIntegrationTest extends AbstractIntegrationTest {

    private static final String EMAIL = "tx@example.com";
    private static final String OTHER_EMAIL = "other@example.com";
    private static final String PASSWORD = "secret";

    private record AccountSession(String accountNumber, String token) {}

    private AccountSession signupAndCreateAccount(String email) {
        var session = signupAndLogin(email, PASSWORD);
        var account = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Main", AccountType.CURRENT), session.token()),
                AccountResponse.class).getBody();
        return new AccountSession(account.accountNumber(), session.token());
    }

    private AccountResponse fetchAccount(String accountNumber, String token) {
        return restTemplate.exchange("/v1/accounts/" + accountNumber,
                HttpMethod.GET, authedRequest(token), AccountResponse.class).getBody();
    }

    @Test
    public void givenOwnedAccount_whenDeposit_thenIncreasesBalance() {
        // given
        var account = signupAndCreateAccount(EMAIL);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("100.00"), "GBP",
                        TransactionType.DEPOSIT, "salary"), account.token()),
                TransactionResponse.class);

        // then
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody().id());
        assertEquals(TransactionType.DEPOSIT, response.getBody().type());
        var refreshed = fetchAccount(account.accountNumber(), account.token());
        assertEquals(0, new BigDecimal("100.00").compareTo(refreshed.balance()));
    }

    @Test
    public void givenSufficientFunds_whenWithdraw_thenDecreasesBalance() {
        // given
        var account = signupAndCreateAccount(EMAIL);
        restTemplate.exchange("/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("100.00"), "GBP",
                        TransactionType.DEPOSIT, "seed"), account.token()),
                TransactionResponse.class);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("30.00"), "GBP",
                        TransactionType.WITHDRAWAL, "atm"), account.token()),
                TransactionResponse.class);

        // then
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        var refreshed = fetchAccount(account.accountNumber(), account.token());
        assertEquals(0, new BigDecimal("70.00").compareTo(refreshed.balance()));
    }

    @Test
    public void givenInsufficientFunds_whenWithdraw_thenReturnsUnprocessable() {
        // given
        var account = signupAndCreateAccount(EMAIL);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("50.00"), "GBP",
                        TransactionType.WITHDRAWAL, "rent"), account.token()),
                Map.class);

        // then
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        var refreshed = fetchAccount(account.accountNumber(), account.token());
        assertEquals(0, BigDecimal.ZERO.compareTo(refreshed.balance()));
    }

    @Test
    public void givenInvalidPayload_whenCreateTransaction_thenReturnsBadRequest() {
        // given
        var account = signupAndCreateAccount(EMAIL);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(Map.of(), account.token()),
                Map.class);

        // then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void givenOtherUsersAccount_whenCreateTransaction_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bobsAccount = signupAndCreateAccount(OTHER_EMAIL);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + bobsAccount.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("10.00"), "GBP",
                        TransactionType.DEPOSIT, null), alice.token()),
                Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenOwnedAccount_whenListTransactions_thenReturnsTransactions() {
        // given
        var account = signupAndCreateAccount(EMAIL);
        restTemplate.exchange("/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("10.00"), "GBP",
                        TransactionType.DEPOSIT, null), account.token()),
                TransactionResponse.class);
        restTemplate.exchange("/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("5.00"), "GBP",
                        TransactionType.WITHDRAWAL, null), account.token()),
                TransactionResponse.class);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.GET, authedRequest(account.token()),
                new ParameterizedTypeReference<List<TransactionResponse>>() {});

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().size());
    }

    @Test
    public void givenOwnedTransaction_whenGetTransaction_thenReturnsOk() {
        // given
        var account = signupAndCreateAccount(EMAIL);
        var tx = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("25.00"), "GBP",
                        TransactionType.DEPOSIT, null), account.token()),
                TransactionResponse.class).getBody();

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions/" + tx.id(),
                HttpMethod.GET, authedRequest(account.token()), TransactionResponse.class);

        // then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(tx.id(), response.getBody().id());
    }

    @Test
    public void givenNoAuthHeader_whenListTransactions_thenReturnsUnauthorized() {
        // when
        var response = restTemplate.getForEntity("/v1/accounts/anything/transactions", Map.class);

        // then
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    public void givenMissingAccount_whenCreateTransaction_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + UUID.randomUUID() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("10.00"), "GBP",
                        TransactionType.DEPOSIT, null), session.token()),
                Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenOtherUsersAccount_whenListTransactions_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bobsAccount = signupAndCreateAccount(OTHER_EMAIL);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + bobsAccount.accountNumber() + "/transactions",
                HttpMethod.GET, authedRequest(alice.token()), Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenMissingAccount_whenListTransactions_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + UUID.randomUUID() + "/transactions",
                HttpMethod.GET, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenOtherUsersAccount_whenGetTransaction_thenReturnsForbidden() {
        // given
        var alice = signupAndLogin(EMAIL, PASSWORD);
        var bobsAccount = signupAndCreateAccount(OTHER_EMAIL);
        var bobsTx = restTemplate.exchange(
                "/v1/accounts/" + bobsAccount.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("10.00"), "GBP",
                        TransactionType.DEPOSIT, null), bobsAccount.token()),
                TransactionResponse.class).getBody();

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + bobsAccount.accountNumber() + "/transactions/" + bobsTx.id(),
                HttpMethod.GET, authedRequest(alice.token()), Map.class);

        // then
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    public void givenMissingAccount_whenGetTransaction_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + UUID.randomUUID() + "/transactions/" + UUID.randomUUID(),
                HttpMethod.GET, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenMissingTransaction_whenGetTransaction_thenReturnsNotFound() {
        // given
        var account = signupAndCreateAccount(EMAIL);

        // when
        var response = restTemplate.exchange(
                "/v1/accounts/" + account.accountNumber() + "/transactions/" + UUID.randomUUID(),
                HttpMethod.GET, authedRequest(account.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void givenTransactionOnDifferentAccount_whenGetTransaction_thenReturnsNotFound() {
        // given
        var session = signupAndLogin(EMAIL, PASSWORD);
        var current = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Current", AccountType.CURRENT), session.token()),
                AccountResponse.class).getBody();
        var savings = restTemplate.exchange("/v1/accounts", HttpMethod.POST,
                authedRequest(new AccountRequest("Savings", AccountType.SAVINGS), session.token()),
                AccountResponse.class).getBody();
        var txOnCurrent = restTemplate.exchange(
                "/v1/accounts/" + current.accountNumber() + "/transactions",
                HttpMethod.POST,
                authedRequest(new TransactionRequest(new BigDecimal("10.00"), "GBP",
                        TransactionType.DEPOSIT, null), session.token()),
                TransactionResponse.class).getBody();

        // when — fetch the current-account tx via the savings-account URL
        var response = restTemplate.exchange(
                "/v1/accounts/" + savings.accountNumber() + "/transactions/" + txOnCurrent.id(),
                HttpMethod.GET, authedRequest(session.token()), Map.class);

        // then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
