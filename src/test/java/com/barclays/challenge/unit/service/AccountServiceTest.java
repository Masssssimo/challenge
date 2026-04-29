package com.barclays.challenge.unit.service;

import com.barclays.challenge.entity.Account;
import com.barclays.challenge.entity.AccountType;
import com.barclays.challenge.exception.ConflictException;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.repository.AccountRepository;
import com.barclays.challenge.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AccountServiceTest {

    private static final String USER_ID = "user-1";
    private static final String OTHER_USER_ID = "other-user";
    private static final String ACCOUNT_NUMBER = "acc-1";
    private static final String MISSING_ACCOUNT_NUMBER = "missing";
    private static final String ACCOUNT_NAME = "Test Account";
    private static final String UPDATED_NAME = "Renamed Account";
    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("100.00");

    private AccountRepository accountRepo;
    private AccountService accountService;

    @BeforeEach
    public void setup() {
        accountRepo = Mockito.mock(AccountRepository.class);
        accountService = new AccountService(accountRepo);
    }

    @Test
    public void givenValidRequest_whenCreateAccount_thenPersistsAndReturnsResponse() {
        // given
        when(accountRepo.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        // when
        var created = accountService.createAccount(USER_ID, ACCOUNT_NAME, AccountType.CURRENT);

        // then
        assertNotNull(created.accountNumber());
        assertEquals(USER_ID, created.userId());
        assertEquals(ACCOUNT_NAME, created.name());
        assertEquals(AccountType.CURRENT, created.accountType());
        assertEquals(0, BigDecimal.ZERO.compareTo(created.balance()));
        verify(accountRepo).save(any(Account.class));
    }

    @Test
    public void givenExistingAccountType_whenCreateAccount_thenThrowsConflict() {
        // given
        when(accountRepo.existsByUserIdAndAccountType(USER_ID, AccountType.CURRENT)).thenReturn(true);

        // when / then
        assertThrows(ConflictException.class,
                () -> accountService.createAccount(USER_ID, ACCOUNT_NAME, AccountType.CURRENT));
        verify(accountRepo, never()).save(any(Account.class));
    }

    @Test
    public void givenUserId_whenListAccounts_thenReturnsAccounts() {
        // given
        when(accountRepo.findByUserId(USER_ID)).thenReturn(List.of());

        // when
        var accounts = accountService.listAccounts(USER_ID);

        // then
        assertEquals(0, accounts.size());
        verify(accountRepo).findByUserId(USER_ID);
    }

    @Test
    public void givenOwnedAccount_whenGetAccount_thenReturnsAccount() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));

        // when
        var res = accountService.getAccount(ACCOUNT_NUMBER, USER_ID);

        // then
        assertEquals(ACCOUNT_NUMBER, res.accountNumber());
    }

    @Test
    public void givenMissingAccount_whenGetAccount_thenThrowsNotFound() {
        // given
        when(accountRepo.findById(MISSING_ACCOUNT_NUMBER)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class, () -> accountService.getAccount(MISSING_ACCOUNT_NUMBER, USER_ID));
    }

    @Test
    public void givenAccountOwnedByOtherUser_whenGetAccount_thenThrowsForbidden() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));

        // when / then
        assertThrows(ForbiddenException.class, () -> accountService.getAccount(ACCOUNT_NUMBER, OTHER_USER_ID));
    }

    @Test
    public void givenOwnedAccount_whenUpdateAccount_thenPersistsAndReturnsResponse() {
        // given
        var stored = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .name(ACCOUNT_NAME)
                .accountType(AccountType.CURRENT)
                .balance(INITIAL_BALANCE)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(stored));
        when(accountRepo.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        // when
        var updated = accountService.updateAccount(ACCOUNT_NUMBER, UPDATED_NAME, AccountType.ISA, USER_ID);

        // then
        assertEquals(UPDATED_NAME, updated.name());
        assertEquals(AccountType.ISA, updated.accountType());

        var captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepo).save(captor.capture());
        var saved = captor.getValue();
        assertEquals(ACCOUNT_NUMBER, saved.getAccountNumber());
        assertEquals(USER_ID, saved.getUserId());
        assertEquals(0, INITIAL_BALANCE.compareTo(saved.getBalance()));
    }

    @Test
    public void givenMissingAccount_whenUpdateAccount_thenThrowsNotFound() {
        // given
        when(accountRepo.findById(MISSING_ACCOUNT_NUMBER)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class,
                () -> accountService.updateAccount(MISSING_ACCOUNT_NUMBER, ACCOUNT_NAME, AccountType.CURRENT, USER_ID));
        verify(accountRepo, never()).save(any(Account.class));
    }

    @Test
    public void givenAccountOwnedByOtherUser_whenUpdateAccount_thenThrowsForbidden() {
        // given
        var existing = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(existing));

        // when / then
        assertThrows(ForbiddenException.class,
                () -> accountService.updateAccount(ACCOUNT_NUMBER, ACCOUNT_NAME, AccountType.CURRENT, OTHER_USER_ID));
        verify(accountRepo, never()).save(any(Account.class));
    }

    @Test
    public void givenNewTypeAlreadyExists_whenUpdateAccount_thenThrowsConflict() {
        // given
        var existing = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .name(ACCOUNT_NAME)
                .accountType(AccountType.CURRENT)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(existing));
        when(accountRepo.existsByUserIdAndAccountType(USER_ID, AccountType.ISA)).thenReturn(true);

        // when / then
        assertThrows(ConflictException.class,
                () -> accountService.updateAccount(ACCOUNT_NUMBER, UPDATED_NAME, AccountType.ISA, USER_ID));
        verify(accountRepo, never()).save(any(Account.class));
    }

    @Test
    public void givenSameType_whenUpdateAccount_thenSkipsConflictCheck() {
        // given
        var existing = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .name(ACCOUNT_NAME)
                .accountType(AccountType.CURRENT)
                .balance(BigDecimal.ZERO)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(existing));
        when(accountRepo.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        // when
        var updated = accountService.updateAccount(ACCOUNT_NUMBER, UPDATED_NAME, AccountType.CURRENT, USER_ID);

        // then
        assertEquals(UPDATED_NAME, updated.name());
        assertEquals(AccountType.CURRENT, updated.accountType());
        verify(accountRepo, never()).existsByUserIdAndAccountType(any(), any());
    }

    @Test
    public void givenOwnedAccount_whenDeleteAccount_thenDeletes() {
        // given
        var stored = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(stored));

        // when
        accountService.deleteAccount(ACCOUNT_NUMBER, USER_ID);

        // then
        verify(accountRepo).delete(stored);
    }

    @Test
    public void givenMissingAccount_whenDeleteAccount_thenThrowsNotFound() {
        // given
        when(accountRepo.findById(MISSING_ACCOUNT_NUMBER)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class, () -> accountService.deleteAccount(MISSING_ACCOUNT_NUMBER, USER_ID));
        verify(accountRepo, never()).delete(any(Account.class));
    }

    @Test
    public void givenAccountOwnedByOtherUser_whenDeleteAccount_thenThrowsForbidden() {
        // given
        var existing = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(existing));

        // when / then
        assertThrows(ForbiddenException.class, () -> accountService.deleteAccount(ACCOUNT_NUMBER, OTHER_USER_ID));
        verify(accountRepo, never()).delete(any(Account.class));
    }
}
