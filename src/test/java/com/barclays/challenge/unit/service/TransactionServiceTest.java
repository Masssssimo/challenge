package com.barclays.challenge.unit.service;

import com.barclays.challenge.entity.Account;
import com.barclays.challenge.entity.Transaction;
import com.barclays.challenge.entity.TransactionType;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.exception.UnprocessableEntityException;
import com.barclays.challenge.repository.AccountRepository;
import com.barclays.challenge.repository.TransactionRepository;
import com.barclays.challenge.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class TransactionServiceTest {

    private static final String USER_ID = "user-1";
    private static final String OTHER_USER_ID = "other-user";
    private static final String ACCOUNT_NUMBER = "acc-1";
    private static final String OTHER_ACCOUNT_NUMBER = "acc-2";
    private static final String MISSING_ACCOUNT_NUMBER = "missing-acc";
    private static final String TRANSACTION_ID = "tx-1";
    private static final String MISSING_TRANSACTION_ID = "missing-tx";
    private static final String CURRENCY = "GBP";
    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("50.00");
    private static final BigDecimal DEPOSIT_AMOUNT = new BigDecimal("25.00");
    private static final BigDecimal WITHDRAWAL_AMOUNT = new BigDecimal("20.00");
    private static final BigDecimal LARGE_WITHDRAWAL = new BigDecimal("100.00");
    private static final BigDecimal POST_DEPOSIT_BALANCE = new BigDecimal("75.00");
    private static final BigDecimal POST_WITHDRAWAL_BALANCE = new BigDecimal("30.00");

    private TransactionRepository transactionRepo;
    private AccountRepository accountRepo;
    private TransactionService transactionService;

    @BeforeEach
    public void setup() {
        transactionRepo = Mockito.mock(TransactionRepository.class);
        accountRepo = Mockito.mock(AccountRepository.class);
        transactionService = new TransactionService(transactionRepo, accountRepo);
    }

    @Test
    public void givenDepositRequest_whenCreateTransaction_thenAddsToBalanceAndPersists() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .balance(INITIAL_BALANCE)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(accountRepo.save(any(Account.class))).then(returnsFirstArg());
        when(transactionRepo.save(any(Transaction.class))).then(returnsFirstArg());

        // when
        var out = transactionService.createTransaction(
                ACCOUNT_NUMBER, DEPOSIT_AMOUNT, CURRENCY, TransactionType.DEPOSIT, null, USER_ID);

        // then
        assertNotNull(out.id());
        assertEquals(USER_ID, out.userId());
        assertEquals(ACCOUNT_NUMBER, out.accountNumber());
        assertEquals(TransactionType.DEPOSIT, out.type());
        assertEquals(0, DEPOSIT_AMOUNT.compareTo(out.amount()));
        assertEquals(0, POST_DEPOSIT_BALANCE.compareTo(account.getBalance()));
        verify(accountRepo).save(account);
        verify(transactionRepo).save(any(Transaction.class));
    }

    @Test
    public void givenWithdrawalRequest_whenCreateTransaction_thenSubtractsFromBalanceAndPersists() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .balance(INITIAL_BALANCE)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(accountRepo.save(any(Account.class))).then(returnsFirstArg());
        when(transactionRepo.save(any(Transaction.class))).then(returnsFirstArg());

        // when
        var out = transactionService.createTransaction(
                ACCOUNT_NUMBER, WITHDRAWAL_AMOUNT, CURRENCY, TransactionType.WITHDRAWAL, null, USER_ID);

        // then
        assertNotNull(out.id());
        assertEquals(TransactionType.WITHDRAWAL, out.type());
        assertEquals(0, WITHDRAWAL_AMOUNT.compareTo(out.amount()));
        assertEquals(0, POST_WITHDRAWAL_BALANCE.compareTo(account.getBalance()));
        verify(accountRepo).save(account);
        verify(transactionRepo).save(any(Transaction.class));
    }

    @Test
    public void givenInsufficientFunds_whenWithdraw_thenThrowsUnprocessable() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .balance(new BigDecimal("10.00"))
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));

        // when / then
        assertThrows(UnprocessableEntityException.class, () -> transactionService.createTransaction(
                ACCOUNT_NUMBER, LARGE_WITHDRAWAL, CURRENCY, TransactionType.WITHDRAWAL, null, USER_ID));
        verify(transactionRepo, never()).save(any(Transaction.class));
        verify(accountRepo, never()).save(any(Account.class));
    }

    @Test
    public void givenAccountOwnedByOtherUser_whenCreateTransaction_thenThrowsForbidden() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .balance(INITIAL_BALANCE)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));

        // when / then
        assertThrows(ForbiddenException.class, () -> transactionService.createTransaction(
                ACCOUNT_NUMBER, DEPOSIT_AMOUNT, CURRENCY, TransactionType.DEPOSIT, null, OTHER_USER_ID));
        verify(transactionRepo, never()).save(any(Transaction.class));
        verify(accountRepo, never()).save(any(Account.class));
    }

    @Test
    public void givenMissingAccount_whenCreateTransaction_thenThrowsNotFound() {
        // given
        when(accountRepo.findById(MISSING_ACCOUNT_NUMBER)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class, () -> transactionService.createTransaction(
                MISSING_ACCOUNT_NUMBER, DEPOSIT_AMOUNT, CURRENCY, TransactionType.DEPOSIT, null, USER_ID));
        verify(transactionRepo, never()).save(any(Transaction.class));
        verify(accountRepo, never()).save(any(Account.class));
    }

    @Test
    public void givenOwnedAccount_whenListTransactions_thenReturnsTransactions() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(transactionRepo.findByAccountNumber(ACCOUNT_NUMBER)).thenReturn(List.of());

        // when
        var transactions = transactionService.listTransactions(ACCOUNT_NUMBER, USER_ID);

        // then
        assertEquals(0, transactions.size());
        verify(transactionRepo).findByAccountNumber(ACCOUNT_NUMBER);
    }

    @Test
    public void givenMissingAccount_whenListTransactions_thenThrowsNotFound() {
        // given
        when(accountRepo.findById(MISSING_ACCOUNT_NUMBER)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class,
                () -> transactionService.listTransactions(MISSING_ACCOUNT_NUMBER, USER_ID));
    }

    @Test
    public void givenAccountOwnedByOtherUser_whenListTransactions_thenThrowsForbidden() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));

        // when / then
        assertThrows(ForbiddenException.class,
                () -> transactionService.listTransactions(ACCOUNT_NUMBER, OTHER_USER_ID));
    }

    @Test
    public void givenOwnedTransaction_whenGetTransaction_thenReturnsTransaction() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        var transaction = Transaction.builder()
                .id(TRANSACTION_ID)
                .accountNumber(ACCOUNT_NUMBER)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(transactionRepo.findById(TRANSACTION_ID)).thenReturn(Optional.of(transaction));

        // when
        var out = transactionService.getTransaction(ACCOUNT_NUMBER, TRANSACTION_ID, USER_ID);

        // then
        assertEquals(TRANSACTION_ID, out.id());
    }

    @Test
    public void givenMissingTransaction_whenGetTransaction_thenThrowsNotFound() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(transactionRepo.findById(MISSING_TRANSACTION_ID)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class,
                () -> transactionService.getTransaction(ACCOUNT_NUMBER, MISSING_TRANSACTION_ID, USER_ID));
    }

    @Test
    public void givenMissingAccount_whenGetTransaction_thenThrowsNotFound() {
        // given
        when(accountRepo.findById(MISSING_ACCOUNT_NUMBER)).thenReturn(Optional.empty());

        // when / then
        assertThrows(NotFoundException.class,
                () -> transactionService.getTransaction(MISSING_ACCOUNT_NUMBER, TRANSACTION_ID, USER_ID));
    }

    @Test
    public void givenTransactionOnDifferentAccount_whenGetTransaction_thenThrowsNotFound() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        var transactionOnOtherAccount = Transaction.builder()
                .id(TRANSACTION_ID)
                .accountNumber(OTHER_ACCOUNT_NUMBER)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));
        when(transactionRepo.findById(TRANSACTION_ID)).thenReturn(Optional.of(transactionOnOtherAccount));

        // when / then
        assertThrows(NotFoundException.class,
                () -> transactionService.getTransaction(ACCOUNT_NUMBER, TRANSACTION_ID, USER_ID));
    }

    @Test
    public void givenAccountOwnedByOtherUser_whenGetTransaction_thenThrowsForbidden() {
        // given
        var account = Account.builder()
                .accountNumber(ACCOUNT_NUMBER)
                .userId(USER_ID)
                .build();
        when(accountRepo.findById(ACCOUNT_NUMBER)).thenReturn(Optional.of(account));

        // when / then
        assertThrows(ForbiddenException.class,
                () -> transactionService.getTransaction(ACCOUNT_NUMBER, TRANSACTION_ID, OTHER_USER_ID));
    }
}
