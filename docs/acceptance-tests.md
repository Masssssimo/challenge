# Acceptance criteria — integration test coverage

Every scenario below is covered by an integration test in `src/test/java/com/barclays/challenge/integration/`.
The suite (49 tests) boots the full Spring context against a `postgres:16-alpine`
Testcontainer:

```bash
./gradlew integrationTest
```

---

## Authentication — `AuthIntegrationTest`

**`POST /v1/auth/login`**

| Scenario                | Status | Test |
|-------------------------|---|---|
| Valid credentials (JWT) | 200 | `givenValidCredentials_whenLogin_thenReturnsToken` |
| Wrong password          | 401 | `givenWrongPassword_whenLogin_thenReturnsUnauthorized` |
| Unknown user            | 401 | `givenUnknownUser_whenLogin_thenReturnsUnauthorized` |
| Empty payload           | 400 | `givenInvalidPayload_whenLogin_thenReturnsBadRequest` |

---

## User management — `UserIntegrationTest`

| Endpoint | Scenario | Status | Test |
|---|---|---|---|
| `POST /v1/users` | Valid signup | 201 | `givenValidPayload_whenCreateUser_thenReturnsCreated` |
| `POST /v1/users` | Missing fields | 400 | `givenInvalidPayload_whenCreateUser_thenReturnsBadRequest` |
| `POST /v1/users` | Duplicate email | 409 | `givenExistingEmail_whenCreateUser_thenReturnsConflict` |
| `GET /v1/users/{id}` | Self | 200 | `givenAuthenticatedUser_whenGetSelf_thenReturnsOk` |
| `GET /v1/users/{id}` | Other user | 403 | `givenAuthenticatedUser_whenGetOtherUser_thenReturnsForbidden` |
| `GET /v1/users/{id}` | Missing user | 404 | `givenAuthenticatedUser_whenGetMissingUser_thenReturnsNotFound` |
| `GET /v1/users/{id}` | No auth header | 401 | `givenNoAuthHeader_whenGetUser_thenReturnsUnauthorized` |
| `PATCH /v1/users/{id}` | Self | 200 | `givenAuthenticatedUser_whenUpdateSelf_thenReturnsOk` |
| `PATCH /v1/users/{id}` | Other user | 403 | `givenAuthenticatedUser_whenUpdateOtherUser_thenReturnsForbidden` |
| `PATCH /v1/users/{id}` | Missing user | 404 | `givenAuthenticatedUser_whenUpdateMissingUser_thenReturnsNotFound` |
| `PATCH /v1/users/{id}` | Empty payload | 400 | `givenInvalidPayload_whenUpdateUser_thenReturnsBadRequest` |
| `DELETE /v1/users/{id}` | Self, no accounts | 204 | `givenOwnerAndNoAccounts_whenDeleteSelf_thenReturnsNoContent` |
| `DELETE /v1/users/{id}` | Self, has accounts | 409 | `givenUserWithAccounts_whenDeleteSelf_thenReturnsConflict` |
| `DELETE /v1/users/{id}` | Other user | 403 | `givenAuthenticatedUser_whenDeleteOtherUser_thenReturnsForbidden` |
| `DELETE /v1/users/{id}` | Missing user | 404 | `givenAuthenticatedUser_whenDeleteMissingUser_thenReturnsNotFound` |

---

## Bank account management — `AccountIntegrationTest`

| Endpoint | Scenario | Status | Test |
|---|---|---|---|
| `POST /v1/accounts` | Valid request | 201 | `givenAuthenticatedUser_whenCreateAccount_thenReturnsCreated` |
| `POST /v1/accounts` | Missing fields | 400 | `givenInvalidPayload_whenCreateAccount_thenReturnsBadRequest` |
| `POST /v1/accounts` | Duplicate type for user | 409 | `givenExistingType_whenCreateSecondAccountOfSameType_thenReturnsConflict` |
| `GET /v1/accounts` | Lists only caller's | 200 | `givenMultipleAccounts_whenListAccounts_thenReturnsOnlyOwnAccounts` |
| `GET /v1/accounts` | No auth header | 401 | `givenNoAuthHeader_whenListAccounts_thenReturnsUnauthorized` |
| `GET /v1/accounts/{n}` | Owned | 200 | `givenOwnedAccount_whenGetAccount_thenReturnsOk` |
| `GET /v1/accounts/{n}` | Other user's | 403 | `givenOtherUsersAccount_whenGetAccount_thenReturnsForbidden` |
| `GET /v1/accounts/{n}` | Missing account | 404 | `givenMissingAccount_whenGetAccount_thenReturnsNotFound` |
| `PATCH /v1/accounts/{n}` | Owned | 200 | `givenOwnedAccount_whenUpdateAccount_thenReturnsOk` |
| `PATCH /v1/accounts/{n}` | Other user's | 403 | `givenOtherUsersAccount_whenUpdateAccount_thenReturnsForbidden` |
| `PATCH /v1/accounts/{n}` | Missing account | 404 | `givenMissingAccount_whenUpdateAccount_thenReturnsNotFound` |
| `PATCH /v1/accounts/{n}` | Empty payload | 400 | `givenInvalidPayload_whenUpdateAccount_thenReturnsBadRequest` |
| `DELETE /v1/accounts/{n}` | Owned | 204 | `givenOwnedAccount_whenDeleteAccount_thenReturnsNoContent` |
| `DELETE /v1/accounts/{n}` | Other user's | 403 | `givenOtherUsersAccount_whenDeleteAccount_thenReturnsForbidden` |
| `DELETE /v1/accounts/{n}` | Missing account | 404 | `givenMissingAccount_whenDeleteAccount_thenReturnsNotFound` |

---

## Transactions — `TransactionIntegrationTest`

| Endpoint | Scenario | Status | Test |
|---|---|---|---|
| `POST /v1/accounts/{n}/transactions` | Deposit | 201 | `givenOwnedAccount_whenDeposit_thenIncreasesBalance` |
| `POST /v1/accounts/{n}/transactions` | Withdrawal, sufficient funds | 201 | `givenSufficientFunds_whenWithdraw_thenDecreasesBalance` |
| `POST /v1/accounts/{n}/transactions` | Withdrawal, insufficient funds | 422 | `givenInsufficientFunds_whenWithdraw_thenReturnsUnprocessable` |
| `POST /v1/accounts/{n}/transactions` | Empty payload | 400 | `givenInvalidPayload_whenCreateTransaction_thenReturnsBadRequest` |
| `POST /v1/accounts/{n}/transactions` | Other user's account | 403 | `givenOtherUsersAccount_whenCreateTransaction_thenReturnsForbidden` |
| `POST /v1/accounts/{n}/transactions` | Missing account | 404 | `givenMissingAccount_whenCreateTransaction_thenReturnsNotFound` |
| `GET /v1/accounts/{n}/transactions` | Lists own | 200 | `givenOwnedAccount_whenListTransactions_thenReturnsTransactions` |
| `GET /v1/accounts/{n}/transactions` | No auth header | 401 | `givenNoAuthHeader_whenListTransactions_thenReturnsUnauthorized` |
| `GET /v1/accounts/{n}/transactions` | Other user's account | 403 | `givenOtherUsersAccount_whenListTransactions_thenReturnsForbidden` |
| `GET /v1/accounts/{n}/transactions` | Missing account | 404 | `givenMissingAccount_whenListTransactions_thenReturnsNotFound` |
| `GET /v1/accounts/{n}/transactions/{tx}` | Owned | 200 | `givenOwnedTransaction_whenGetTransaction_thenReturnsOk` |
| `GET /v1/accounts/{n}/transactions/{tx}` | Other user's account | 403 | `givenOtherUsersAccount_whenGetTransaction_thenReturnsForbidden` |
| `GET /v1/accounts/{n}/transactions/{tx}` | Missing account | 404 | `givenMissingAccount_whenGetTransaction_thenReturnsNotFound` |
| `GET /v1/accounts/{n}/transactions/{tx}` | Missing transactionId | 404 | `givenMissingTransaction_whenGetTransaction_thenReturnsNotFound` |
| `GET /v1/accounts/{n}/transactions/{tx}` | Tx belongs to another account | 404 | `givenTransactionOnDifferentAccount_whenGetTransaction_thenReturnsNotFound` |
