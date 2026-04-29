package com.barclays.challenge.unit.service;

import com.barclays.challenge.entity.Address;
import com.barclays.challenge.entity.User;
import com.barclays.challenge.exception.ConflictException;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.repository.AccountRepository;
import com.barclays.challenge.repository.UserRepository;
import com.barclays.challenge.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class UserServiceTest {

    private static final String USER_ID = "foo";
    private static final String OTHER_USER_ID = "bar";
    private static final String MISSING_USER_ID = "baz";
    private static final String NAME = "foo bar";
    private static final String UPDATED_NAME = "foo bar renamed";
    private static final String EMAIL = "foo@bar.com";
    private static final String PHONE_NUMBER = "+44 7700 900000";
    private static final String UPDATED_PHONE_NUMBER = "+44 7700 900001";
    private static final String PASSWORD = "secret";

    private static final Address ADDRESS = Address.builder()
            .line1("line1")
            .line2("line2")
            .postcode("postcode")
            .town("town")
            .county("county")
            .build();

    private UserRepository userRepository;
    private AccountRepository accountRepository;
    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    public void setup() {
        userRepository = Mockito.mock(UserRepository.class);
        accountRepository = Mockito.mock(AccountRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        userService = new UserService(userRepository, accountRepository, passwordEncoder);
    }

    @Test
    public void givenValidRequest_whenCreateUser_thenPersistsHashedPasswordAndReturnsResponse() {
        // given
        when(userRepository.save(any(User.class))).then(returnsFirstArg());

        // when
        var resp = userService.createUser(NAME, EMAIL, PHONE_NUMBER, ADDRESS, PASSWORD);

        // then
        assertNotNull(resp.id());
        assertEquals(NAME, resp.name());
        assertEquals(EMAIL, resp.email());
        assertEquals(PHONE_NUMBER, resp.phoneNumber());
        assertEquals("line1", resp.address().getLine1());

        var captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(1)).save(captor.capture());
        var saved = captor.getValue();
        assertNotEquals(PASSWORD, saved.getPassword());
        assertTrue(passwordEncoder.matches(PASSWORD, saved.getPassword()));
    }

    @Test
    public void givenExistingEmail_whenCreateUser_thenThrowsConflict() {
        // given
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        // when / then
        assertThrows(ConflictException.class,
                () -> userService.createUser(NAME, EMAIL, PHONE_NUMBER, ADDRESS, PASSWORD));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void givenOwnedUser_whenGetUser_thenReturnsUser() {
        // given
        var user = User.builder().id(USER_ID).name(NAME).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        // when
        var res = userService.getUser(USER_ID, USER_ID);

        // then
        assertEquals(NAME, res.name());
    }

    @Test
    public void givenMissingUser_whenGetUser_thenThrowsNotFound() {
        // given
        when(userRepository.findById(MISSING_USER_ID)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class, () -> userService.getUser(MISSING_USER_ID, USER_ID));
    }

    @Test
    public void givenUserOwnedByOtherUser_whenGetUser_thenThrowsForbidden() {
        // given
        var user = User.builder().id(USER_ID).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        // when / then
        assertThrows(ForbiddenException.class, () -> userService.getUser(USER_ID, OTHER_USER_ID));
    }

    @Test
    public void givenOwnedUser_whenUpdateUser_thenPersistsAndReturnsResponse() {
        // given
        var existing = User.builder()
                .id(USER_ID)
                .name(NAME)
                .phoneNumber(PHONE_NUMBER)
                .build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).then(returnsFirstArg());

        // when
        var updated = userService.updateUser(USER_ID, UPDATED_NAME, UPDATED_PHONE_NUMBER, ADDRESS, USER_ID);

        // then
        assertEquals(USER_ID, updated.id());
        assertEquals(UPDATED_NAME, updated.name());
        assertEquals(UPDATED_PHONE_NUMBER, updated.phoneNumber());
    }

    @Test
    public void givenMissingUser_whenUpdateUser_thenThrowsNotFound() {
        // given
        when(userRepository.findById(MISSING_USER_ID)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class,
                () -> userService.updateUser(MISSING_USER_ID, NAME, PHONE_NUMBER, ADDRESS, MISSING_USER_ID));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void givenUserOwnedByOtherUser_whenUpdateUser_thenThrowsForbidden() {
        // given
        var existing = User.builder().id(USER_ID).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existing));

        // when / then
        assertThrows(ForbiddenException.class,
                () -> userService.updateUser(USER_ID, NAME, PHONE_NUMBER, ADDRESS, OTHER_USER_ID));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void givenOwnerAndNoAccounts_whenDeleteUser_thenDeletes() {
        // given
        var existing = User.builder().id(USER_ID).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existing));
        when(accountRepository.existsByUserId(USER_ID)).thenReturn(false);

        // when
        userService.deleteUser(USER_ID, USER_ID);

        // then
        verify(userRepository).deleteById(USER_ID);
    }

    @Test
    public void givenMissingUser_whenDeleteUser_thenThrowsNotFound() {
        // given
        when(userRepository.findById(MISSING_USER_ID)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class, () -> userService.deleteUser(MISSING_USER_ID, MISSING_USER_ID));
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    public void givenUserOwnedByOtherUser_whenDeleteUser_thenThrowsForbidden() {
        // given
        var existing = User.builder().id(USER_ID).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existing));

        // when / then
        assertThrows(ForbiddenException.class, () -> userService.deleteUser(USER_ID, OTHER_USER_ID));
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    public void givenUserHasAccounts_whenDeleteUser_thenThrowsConflict() {
        // given
        var existing = User.builder().id(USER_ID).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(existing));
        when(accountRepository.existsByUserId(USER_ID)).thenReturn(true);

        // when / then
        assertThrows(ConflictException.class, () -> userService.deleteUser(USER_ID, USER_ID));
        verify(userRepository, never()).deleteById(any());
    }
}
