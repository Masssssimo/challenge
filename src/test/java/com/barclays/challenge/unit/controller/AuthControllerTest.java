package com.barclays.challenge.unit.controller;

import com.barclays.challenge.exception.UnauthorizedException;
import com.barclays.challenge.model.AuthRequest;
import com.barclays.challenge.model.AuthResponse;
import com.barclays.challenge.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthControllerTest {

    private static final String EMAIL = "alice@example.com";
    private static final String PASSWORD = "secret";
    private static final String TOKEN = "tok";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Autowired
    private ObjectMapper mapper;

    private static final AuthRequest VALID_REQUEST = new AuthRequest(EMAIL, PASSWORD);

    @Test
    public void givenValidCredentials_whenLogin_thenReturnsToken() throws Exception {
        // given
        when(authService.authenticate(EMAIL, PASSWORD)).thenReturn(new AuthResponse(TOKEN));

        // when / then
        mockMvc.perform(post("/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isOk());

        verify(authService).authenticate(EMAIL, PASSWORD);
    }

    @Test
    public void givenInvalidPayload_whenLogin_thenReturnsBadRequest() throws Exception {
        // when / then
        mockMvc.perform(post("/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void givenInvalidCredentials_whenLogin_thenReturnsUnauthorized() throws Exception {
        // given
        when(authService.authenticate(EMAIL, PASSWORD))
                .thenThrow(new UnauthorizedException("Invalid credentials"));

        // when / then
        mockMvc.perform(post("/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isUnauthorized());
    }
}
