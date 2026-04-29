package com.barclays.challenge.integration;

import com.barclays.challenge.entity.Address;
import com.barclays.challenge.model.AuthRequest;
import com.barclays.challenge.model.AuthResponse;
import com.barclays.challenge.model.UserRequest;
import com.barclays.challenge.model.UserResponse;
import com.barclays.challenge.repository.AccountRepository;
import com.barclays.challenge.repository.TransactionRepository;
import com.barclays.challenge.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    private static final String POSTGRES_IMAGE = "postgres:16-alpine";
    private static final String DB_NAME = "challenge_test";
    private static final String DB_USER = "test";
    private static final String DB_PASSWORD = "test";

    public static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(POSTGRES_IMAGE)
            .withDatabaseName(DB_NAME)
            .withUsername(DB_USER)
            .withPassword(DB_PASSWORD);

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    protected static final Address DEFAULT_ADDRESS = Address.builder()
            .line1("1 Main Street")
            .town("London")
            .postcode("SW1A 1AA")
            .build();

    @Autowired
    protected TestRestTemplate restTemplate;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void cleanDatabase() {
        transactionRepository.deleteAllInBatch();
        accountRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    protected UserResponse signupUser(String email, String password) {
        var request = new UserRequest("Test User", email, "+44 7700 900000", DEFAULT_ADDRESS, password);
        return restTemplate.postForEntity("/v1/users", request, UserResponse.class).getBody();
    }

    protected String login(String email, String password) {
        var request = new AuthRequest(email, password);
        return restTemplate.postForEntity("/v1/auth/login", request, AuthResponse.class).getBody().token();
    }

    protected UserSession signupAndLogin(String email, String password) {
        var user = signupUser(email, password);
        var token = login(email, password);
        return new UserSession(user.id(), token);
    }

    protected HttpHeaders authHeaders(String token) {
        var headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    protected <T> HttpEntity<T> authedRequest(T body, String token) {
        return new HttpEntity<>(body, authHeaders(token));
    }

    protected HttpEntity<Void> authedRequest(String token) {
        return new HttpEntity<>(authHeaders(token));
    }

    public record UserSession(String userId, String token) {}
}
