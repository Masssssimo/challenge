package com.barclays.challenge.unit.controller;

import com.barclays.challenge.entity.Address;
import com.barclays.challenge.exception.ConflictException;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.model.UserRequest;
import com.barclays.challenge.model.UserResponse;
import com.barclays.challenge.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class UserControllerTest {

    private static final String USER_ID = "foo";
    private static final String OTHER_USER_ID = "bar";
    private static final String MISSING_USER_ID = "baz";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Autowired
    private ObjectMapper mapper;

    private static final Address ADDRESS = Address.builder()
            .line1("l1").town("t").postcode("p").build();
    private static final UserRequest VALID_REQUEST =
            new UserRequest("name", "foo@bar.com", "+0", ADDRESS, "pw");
    private static final UserResponse EMPTY_RESPONSE =
            new UserResponse(null, null, null, null, null);

    @Test
    public void givenValidPayload_whenCreateUser_thenReturnsCreated() throws Exception {
        // given
        when(userService.createUser(any(), any(), any(), any(), any())).thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(post("/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isCreated());

        verify(userService).createUser(any(), any(), any(), any(), any());
    }

    @Test
    public void givenInvalidPayload_whenCreateUser_thenReturnsBadRequest() throws Exception {
        // when / then
        mockMvc.perform(post("/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnedUser_whenGetUser_thenReturnsOk() throws Exception {
        // given
        when(userService.getUser(USER_ID, USER_ID)).thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(get("/v1/users/" + USER_ID))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingUser_whenGetUser_thenReturnsNotFound() throws Exception {
        // given
        when(userService.getUser(eq(MISSING_USER_ID), eq(USER_ID)))
                .thenThrow(new NotFoundException("User not found " + MISSING_USER_ID));

        // when / then
        mockMvc.perform(get("/v1/users/" + MISSING_USER_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAuthenticatedAsDifferentUser_whenGetUser_thenReturnsForbidden() throws Exception {
        // given
        when(userService.getUser(eq(OTHER_USER_ID), eq(USER_ID)))
                .thenThrow(new ForbiddenException("Forbidden"));

        // when / then
        mockMvc.perform(get("/v1/users/" + OTHER_USER_ID))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnedUser_whenUpdateUser_thenReturnsOk() throws Exception {
        // given
        when(userService.updateUser(eq(USER_ID), any(), any(), any(), eq(USER_ID))).thenReturn(EMPTY_RESPONSE);

        // when / then
        mockMvc.perform(patch("/v1/users/" + USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAuthenticatedAsDifferentUser_whenUpdateUser_thenReturnsForbidden() throws Exception {
        // given
        when(userService.updateUser(eq(OTHER_USER_ID), any(), any(), any(), eq(USER_ID)))
                .thenThrow(new ForbiddenException("Forbidden"));

        // when / then
        mockMvc.perform(patch("/v1/users/" + OTHER_USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = MISSING_USER_ID)
    public void givenMissingUser_whenUpdateUser_thenReturnsNotFound() throws Exception {
        // given
        when(userService.updateUser(eq(MISSING_USER_ID), any(), any(), any(), eq(MISSING_USER_ID)))
                .thenThrow(new NotFoundException("User not found " + MISSING_USER_ID));

        // when / then
        mockMvc.perform(patch("/v1/users/" + MISSING_USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(VALID_REQUEST)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenOwnerAndNoAccounts_whenDeleteUser_thenReturnsNoContent() throws Exception {
        // when / then
        mockMvc.perform(delete("/v1/users/" + USER_ID))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenAuthenticatedAsDifferentUser_whenDeleteUser_thenReturnsForbidden() throws Exception {
        // given
        doThrow(new ForbiddenException("Forbidden")).when(userService).deleteUser(OTHER_USER_ID, USER_ID);

        // when / then
        mockMvc.perform(delete("/v1/users/" + OTHER_USER_ID))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenMissingUser_whenDeleteUser_thenReturnsNotFound() throws Exception {
        // given
        doThrow(new NotFoundException("User not found " + MISSING_USER_ID))
                .when(userService).deleteUser(MISSING_USER_ID, USER_ID);

        // when / then
        mockMvc.perform(delete("/v1/users/" + MISSING_USER_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = USER_ID)
    public void givenUserHasAccounts_whenDeleteUser_thenReturnsConflict() throws Exception {
        // given
        doThrow(new ConflictException("Cannot delete user with existing bank accounts"))
                .when(userService).deleteUser(USER_ID, USER_ID);

        // when / then
        mockMvc.perform(delete("/v1/users/" + USER_ID))
                .andExpect(status().isConflict());
    }
}
