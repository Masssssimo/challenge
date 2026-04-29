# Barclays Code Challenge — API & Tests

A Spring Boot 3.5 / Java 25 REST API for a simple banking domain (users, bank accounts, transactions). JWT-secured, JPA-persisted, covered by unit and integration tests.

## Tech stack
- **Java 25** — records, pattern matching, virtual threads, unnamed variables (`_`)
- **Spring Boot 3.5** — Web, Data JPA, Validation, Security
- **Lombok** — `@RequiredArgsConstructor`, `@Slf4j`, `@Builder(toBuilder=true)`
- **JJWT** — JWT signing/verification (HS256); **BCrypt** for password hashing
- **Flyway** — DB migrations
- **H2** for `bootRun` / unit tests; **Testcontainers (PostgreSQL 16)** for integration tests
- **SpringDoc OpenAPI** — Swagger UI at `/swagger-ui/index.html`
- **Tests**: JUnit 5, Mockito, `TestRestTemplate`, AssertJ

## Prerequisites
- Java 25
- Docker (for Testcontainers integration tests)

## Build & run

```bash
./gradlew clean build              # compile + unit tests
./gradlew bootRun                  # start the app on :8080
```

All endpoints are mounted under `/api` (see `server.servlet.context-path` in [application.yaml](src/main/resources/application.yaml)).

- Swagger UI: <http://localhost:8080/api/swagger-ui/index.html>
- OpenAPI spec: [`openapi.yaml`](openapi.yaml) — covers `/v1/auth/login`, `/v1/users*`, `/v1/accounts*`, `/v1/accounts/{id}/transactions*`. Regenerate with `./gradlew generateOpenApiDocs` (boots the app, scrapes `/v3/api-docs.yaml`, writes the file).

## Tests

```bash
./gradlew test               # unit tests
./gradlew integrationTest    # integration tests (requires Docker)
```

Unit tests live under `src/test/java/com/barclays/challenge/unit/` (Mockito / `@WebMvcTest`-style); integration tests under `src/test/java/com/barclays/challenge/integration/` (Spring + Testcontainers Postgres). `integrationTest` is not wired into `check`, so `./gradlew build` runs unit tests only.

## Manual smoke test

> All paths assume the `/api` context prefix — i.e. `POST /v1/users` is `POST http://localhost:8080/api/v1/users`.

1. Create a user — `POST /v1/users` (open, no auth):
   ```json
   {
     "name": "Alice",
     "email": "alice@example.com",
     "phoneNumber": "+44 7700 900000",
     "address": {
       "line1": "1 Main Street",
       "line2": null,
       "town": "London",
       "county": "Greater London",
       "postcode": "SW1A 1AA"
     },
     "password": "secret"
   }
   ```
2. Log in — `POST /v1/auth/login` with `{ "email": "...", "password": "..." }` → returns `{ "token": "<jwt>" }`. In Swagger UI click **Authorize** and paste the token.
3. Create an account — `POST /v1/accounts` (`accountType` ∈ `current`/`savings`/`isa`/`joint`/`student`):
   ```json
   { "name": "Main current", "accountType": "current" }
   ```
4. Deposit / withdraw — `POST /v1/accounts/{accountNumber}/transactions` (`type` is `deposit` or `withdrawal`):
   ```json
   { "amount": 100.00, "currency": "GBP", "type": "deposit", "reference": "salary" }
   ```

## Requirements coverage

Every functional scenario from the brief is exercised by an integration test (49 in total).

| Area | Endpoint | Scenarios covered |
|---|---|---|
| Auth | `POST /v1/auth/login` | success → JWT (200), wrong password / unknown user (401), invalid payload (400) |
| User CRUD | `POST/GET/PATCH/DELETE /v1/users[/{id}]` | create (201/400/409), get (200/401/403/404), update (200/400/403/404), delete (204/403/404/409 if owns accounts) |
| Account CRUD | `POST/GET/PATCH/DELETE /v1/accounts[/{id}]` | create (201/400/409 duplicate type), list (200/401), get (200/403/404), update (200/400/403/404), delete (204/403/404) |
| Transactions | `POST/GET /v1/accounts/{id}/transactions[/{txId}]` | deposit/withdraw (201), insufficient funds (422), forbidden (403), validation (400), list (200/401), fetch single (200) |

## Architecture

```
com.barclays.challenge
├── controller/    # REST controllers (thin pass-through)
├── service/       # Business logic (@Transactional where needed)
├── repository/    # Spring Data JPA interfaces
├── entity/        # JPA entities (User, Account, Transaction, Address, AccountType, TransactionType)
├── model/         # Request/response records (AuthRequest, UserRequest, AccountResponse, …)
├── exception/     # NotFoundException, ForbiddenException, ConflictException, …
├── security/      # JwtFilter, JwtUtil
└── config/        # SecurityConfig, GlobalExceptionHandler, OpenApiConfig
```

JPA entities live in `entity/`; HTTP-shape records live in `model/`. Services translate between them — entities never leak past the service boundary.

## Security

- **Login** issues a 1-hour HS256 JWT whose subject is the user id.
- **`JwtFilter`** parses `Authorization: Bearer …` and populates the `SecurityContext`. Malformed/expired tokens are silently ignored — the request isn't authenticated and Spring's `AuthenticationEntryPoint` returns a JSON `401`.
- **`SecurityConfig`** is stateless; only `/v1/auth/**`, `POST /v1/users`, and Swagger paths are public.
- **Passwords** are hashed with BCrypt before persistence; login uses `passwordEncoder.matches(...)`.
- **Ownership checks** in services compare path id ↔ authenticated principal id; mismatch → `ForbiddenException`.
- **JWT secret** comes from `${JWT_SECRET}` (dev default in `application.yaml` — set the env var in any real deployment).

## Data & money

- Monetary fields are **`BigDecimal`** (`@Column(precision = 19, scale = 2)`) — no float drift.
- IDs (`User.id`, `Account.accountNumber`, `Transaction.id`) are **UUIDs**.
- `TransactionType` / `AccountType` are enums with `@JsonValue`/`@JsonCreator` — wire format is lowercase (`"deposit"`, `"current"`), Java side uses uppercase constants.
- Entity `equals`/`hashCode` use the JPA-friendly id-based pattern.
- `ddl-auto: validate` — Hibernate refuses to start if entity mappings disagree with the Flyway schema.

## Error contract

| Status | Trigger |
|---|---|
| 400 | Bean validation (`@NotNull` etc.) on `@Valid @RequestBody` — body is a `field → message` map |
| 401 | Missing/invalid JWT, or wrong credentials on login |
| 403 | Authenticated but not the owner of the resource |
| 404 | Resource (user / account / transaction) doesn't exist |
| 409 | Delete user with bank accounts still attached |
| 422 | Withdrawal exceeds balance |
| 500 | Unhandled exception (logged via SLF4J; generic `"Internal server error"` body) |

All non-validation responses share `{"message": "..."}` via the `ErrorResponse` record.
