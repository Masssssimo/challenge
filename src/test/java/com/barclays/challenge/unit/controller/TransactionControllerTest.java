package com.barclays.challenge.unit.controller;

import com.barclays.challenge.entity.TransactionType;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.exception.UnprocessableEntityException;
import com.barclays.challenge.model.TransactionRequest;
import com.barclays.challenge.model.TransactionResponse;
import com.barclays.challenge.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class TransactionControllerTest {

    private static final String USER_ID = "test-user";
    private static final String ACCOUNT_NUMBER = "acc-1";
    private static final String MISSING_ACCOUNT_NUMBER = "missing-acc";
    private static final String OTHER_ACCOUNT = "acc-other";
    private static final String TRANSACTION_ID = "tx-1";
    private static final String MISSING_TRANSACTION_ID = "missing-tx";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionService transactionService;

    @Autowired
    private ObjectMapper mapper;

    private static final TransactionRequest VALID_REQUEST =
            new TransactionRequest(BigDecimal.TEN, "GBP", TransactionType.DEPOSIT, null);
    private static final TransactionResponse EMPTY_RESPONSE =
            new TransactionResponse(null, null, null, null, null, null, null);

    @Test
    @WithMockUser(username = USER_ID)
    public void givenValidPayload_whenCreateTransaction_thenReturnsCreated() throws Exception {
        // given
        when(transactionService.createTransaction(eq(ACCOUNT_NUMBER), any(), any(), any(), any(), eq(USER_ID)))
                .thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(post("/v1/accounts/" + ACCOUNT_NUMBER + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenInvalidPayload_whenCreateTransaction_thenReturnsBadRequest() throws Exception {
        // when / then
        mockMvc.perform(post("/v1/accounts/" + ACCOUNT_NUMBER + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenInsufficientFunds_whenCreateTransaction_thenReturnsUnprocessable() throws Exception {
        // given
        when(transactionService.createTransaction(eq(ACCOUNT_NUMBER), any(), any(), any(), any(), eq(USER_ID)))
                .thenThrow(new UnprocessableEntityException("Insufficient funds"));

        // when / then
        mockMvc.perform(post("/v1/accounts/" + ACCOUNT_NUMBER + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingAccount_whenCreateTransaction_thenReturnsNotFound() throws Exception {
        // given
        when(transactionService.createTransaction(eq(MISSING_ACCOUNT_NUMBER), any(), any(), any(), any(), eq(USER_ID)))
                .thenThrow(new NotFoundException("Account not found " + MISSING_ACCOUNT_NUMBER));

        // when / then
        mockMvc.perform(post("/v1/accounts/" + MISSING_ACCOUNT_NUMBER + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAccountOwnedByOtherUser_whenCreateTransaction_thenReturnsForbidden() throws Exception {
        // given
        when(transactionService.createTransaction(eq(OTHER_ACCOUNT), any(), any(), any(), any(), eq(USER_ID)))
                .thenThrow(new ForbiddenException("Forbidden"));

        // when / then
        mockMvc.perform(post("/v1/accounts/" + OTHER_ACCOUNT + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnedAccount_whenListTransactions_thenReturnsOk() throws Exception {
        // given
        when(transactionService.listTransactions(ACCOUNT_NUMBER, USER_ID)).thenReturn(List.of());

        // when / then
        mockMvc.perform(get("/v1/accounts/" + ACCOUNT_NUMBER + "/transactions"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingAccount_whenListTransactions_thenReturnsNotFound() throws Exception {
        // given
        when(transactionService.listTransactions(MISSING_ACCOUNT_NUMBER, USER_ID))
                .thenThrow(new NotFoundException("Account not found " + MISSING_ACCOUNT_NUMBER));

        // when / then
        mockMvc.perform(get("/v1/accounts/" + MISSING_ACCOUNT_NUMBER + "/transactions"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAccountOwnedByOtherUser_whenListTransactions_thenReturnsForbidden() throws Exception {
        // given
        when(transactionService.listTransactions(OTHER_ACCOUNT, USER_ID))
                .thenThrow(new ForbiddenException("Forbidden"));

        // when / then
        mockMvc.perform(get("/v1/accounts/" + OTHER_ACCOUNT + "/transactions"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnedTransaction_whenGetTransaction_thenReturnsOk() throws Exception {
        // given
        when(transactionService.getTransaction(ACCOUNT_NUMBER, TRANSACTION_ID, USER_ID)).thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(get("/v1/accounts/" + ACCOUNT_NUMBER + "/transactions/" + TRANSACTION_ID))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingTransaction_whenGetTransaction_thenReturnsNotFound() throws Exception {
        // given
        when(transactionService.getTransaction(ACCOUNT_NUMBER, MISSING_TRANSACTION_ID, USER_ID))
                .thenThrow(new NotFoundException("Transaction not found"));

        // when / then
        mockMvc.perform(get("/v1/accounts/" + ACCOUNT_NUMBER + "/transactions/" + MISSING_TRANSACTION_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAccountOwnedByOtherUser_whenGetTransaction_thenReturnsForbidden() throws Exception {
        // given
        when(transactionService.getTransaction(OTHER_ACCOUNT, TRANSACTION_ID, USER_ID))
                .thenThrow(new ForbiddenException("Forbidden"));

        // when / then
        mockMvc.perform(get("/v1/accounts/" + OTHER_ACCOUNT + "/transactions/" + TRANSACTION_ID))
                .andExpect(status().isForbidden());
    }
}
