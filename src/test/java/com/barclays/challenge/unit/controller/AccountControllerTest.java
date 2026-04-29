package com.barclays.challenge.unit.controller;

import com.barclays.challenge.entity.AccountType;
import com.barclays.challenge.exception.ConflictException;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.model.AccountRequest;
import com.barclays.challenge.model.AccountResponse;
import com.barclays.challenge.service.AccountService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class AccountControllerTest {

    private static final String USER_ID = "test-user";
    private static final String ACCOUNT_NUMBER = "acc-1";
    private static final String MISSING_ACCOUNT_NUMBER = "missing";
    private static final String OTHER_ACCOUNT = "acc-other";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @Autowired
    private ObjectMapper mapper;

    private static final AccountRequest VALID_REQUEST = new AccountRequest("account name", AccountType.CURRENT);
    private static final AccountResponse EMPTY_RESPONSE = new AccountResponse(null, null, null, null, null, null, null);

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAuthenticatedUser_whenListAccounts_thenReturnsOk() throws Exception {
        // given
        when(accountService.listAccounts(USER_ID)).thenReturn(List.of());

        // when / then
        mockMvc.perform(get("/v1/accounts"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenValidPayload_whenCreateAccount_thenReturnsCreated() throws Exception {
        // given
        when(accountService.createAccount(any(), any(), any())).thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(post("/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenInvalidPayload_whenCreateAccount_thenReturnsBadRequest() throws Exception {
        // when / then
        mockMvc.perform(post("/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenDuplicateType_whenCreateAccount_thenReturnsConflict() throws Exception {
        // given
        when(accountService.createAccount(eq(USER_ID), any(), any()))
                .thenThrow(new ConflictException("User already has an account of type CURRENT"));

        // when / then
        mockMvc.perform(post("/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnedAccount_whenGetAccount_thenReturnsOk() throws Exception {
        // given
        when(accountService.getAccount(ACCOUNT_NUMBER, USER_ID)).thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(get("/v1/accounts/" + ACCOUNT_NUMBER))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingAccount_whenGetAccount_thenReturnsNotFound() throws Exception {
        // given
        when(accountService.getAccount(eq(MISSING_ACCOUNT_NUMBER), eq(USER_ID)))
                .thenThrow(new NotFoundException("Account not found " + MISSING_ACCOUNT_NUMBER));

        // when / then
        mockMvc.perform(get("/v1/accounts/" + MISSING_ACCOUNT_NUMBER))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAccountOwnedByOtherUser_whenGetAccount_thenReturnsForbidden() throws Exception {
        // given
        when(accountService.getAccount(eq(OTHER_ACCOUNT), eq(USER_ID)))
                .thenThrow(new ForbiddenException("Forbidden"));

        // when / then
        mockMvc.perform(get("/v1/accounts/" + OTHER_ACCOUNT))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnedAccount_whenUpdateAccount_thenReturnsOk() throws Exception {
        // given
        when(accountService.updateAccount(eq(ACCOUNT_NUMBER), any(), any(), eq(USER_ID))).thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(patch("/v1/accounts/" + ACCOUNT_NUMBER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenInvalidPayload_whenUpdateAccount_thenReturnsBadRequest() throws Exception {
        // when / then
        mockMvc.perform(patch("/v1/accounts/" + ACCOUNT_NUMBER)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingAccount_whenUpdateAccount_thenReturnsNotFound() throws Exception {
        // given
        when(accountService.updateAccount(eq(MISSING_ACCOUNT_NUMBER), any(), any(), eq(USER_ID)))
                .thenThrow(new NotFoundException("Account not found " + MISSING_ACCOUNT_NUMBER));

        // when / then
        mockMvc.perform(patch("/v1/accounts/" + MISSING_ACCOUNT_NUMBER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAccountOwnedByOtherUser_whenUpdateAccount_thenReturnsForbidden() throws Exception {
        // given
        when(accountService.updateAccount(eq(OTHER_ACCOUNT), any(), any(), eq(USER_ID)))
                .thenThrow(new ForbiddenException("Forbidden"));

        // when / then
        mockMvc.perform(patch("/v1/accounts/" + OTHER_ACCOUNT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenDuplicateType_whenUpdateAccount_thenReturnsConflict() throws Exception {
        // given
        when(accountService.updateAccount(eq(ACCOUNT_NUMBER), any(), any(), eq(USER_ID)))
                .thenThrow(new ConflictException("User already has an account of type CURRENT"));

        // when / then
        mockMvc.perform(patch("/v1/accounts/" + ACCOUNT_NUMBER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnedAccount_whenDeleteAccount_thenReturnsNoContent() throws Exception {
        // when / then
        mockMvc.perform(delete("/v1/accounts/" + ACCOUNT_NUMBER))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingAccount_whenDeleteAccount_thenReturnsNotFound() throws Exception {
        // given
        doThrow(new NotFoundException("Account not found " + MISSING_ACCOUNT_NUMBER))
                .when(accountService).deleteAccount(MISSING_ACCOUNT_NUMBER, USER_ID);

        // when / then
        mockMvc.perform(delete("/v1/accounts/" + MISSING_ACCOUNT_NUMBER))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAccountOwnedByOtherUser_whenDeleteAccount_thenReturnsForbidden() throws Exception {
        // given
        doThrow(new ForbiddenException("Forbidden"))
                .when(accountService).deleteAccount(OTHER_ACCOUNT, USER_ID);

        // when / then
        mockMvc.perform(delete("/v1/accounts/" + OTHER_ACCOUNT))
                .andExpect(status().isForbidden());
    }
}
