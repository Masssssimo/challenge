package com.barclays.challenge.service;

import com.barclays.challenge.entity.Account;
import com.barclays.challenge.entity.Transaction;
import com.barclays.challenge.entity.TransactionType;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.exception.UnprocessableEntityException;
import com.barclays.challenge.model.TransactionResponse;
import com.barclays.challenge.repository.AccountRepository;
import com.barclays.challenge.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {
    private static final String ACCOUNT_NOT_FOUND = "Account not found %s";
    private static final String FORBIDDEN = "Forbidden";
    private static final String INSUFFICIENT_FUNDS = "Insufficient funds";
    private static final String TRANSACTION_NOT_FOUND = "Transaction not found";

    private final TransactionRepository transactionRepo;
    private final AccountRepository accountRepo;

    // @Transactional spans the balance update and the transaction insert so they commit together.
    @Transactional
    public TransactionResponse createTransaction(String accountNumber,
                                                 BigDecimal amount,
                                                 String currency,
                                                 TransactionType type,
                                                 String reference,
                                                 String userId) {
        return switch (type) {
            case DEPOSIT -> deposit(accountNumber, amount, currency, reference, userId);
            case WITHDRAWAL -> withdraw(accountNumber, amount, currency, reference, userId);
        };
    }

    public TransactionResponse deposit(String accountNumber,
                                       BigDecimal amount,
                                       String currency,
                                       String reference,
                                       String userId) {
        var account = loadUserAccount(accountNumber, userId);

        account.setBalance(account.getBalance().add(amount));
        accountRepo.save(account);

        return persistTransaction(accountNumber, userId, amount, currency, TransactionType.DEPOSIT, reference);
    }

    public TransactionResponse withdraw(String accountNumber,
                                        BigDecimal amount,
                                        String currency,
                                        String reference,
                                        String userId) {
        var account = loadUserAccount(accountNumber, userId);

        if (account.getBalance().compareTo(amount) < 0) {
            throw new UnprocessableEntityException(INSUFFICIENT_FUNDS);
        }

        account.setBalance(account.getBalance().subtract(amount));
        accountRepo.save(account);

        return persistTransaction(accountNumber, userId, amount, currency, TransactionType.WITHDRAWAL, reference);
    }

    public List<TransactionResponse> listTransactions(String accountNumber, String userId) {
        loadUserAccount(accountNumber, userId);

        return transactionRepo.findByAccountNumber(accountNumber).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    public TransactionResponse getTransaction(String accountNumber, String transactionId, String userId) {
        loadUserAccount(accountNumber, userId);

        var tx = transactionRepo.findById(transactionId)
                .orElseThrow(() -> new NotFoundException(TRANSACTION_NOT_FOUND));

        if (!tx.getAccountNumber().equals(accountNumber)) {
            throw new NotFoundException(TRANSACTION_NOT_FOUND);
        }

        return TransactionResponse.from(tx);
    }

    private Account loadUserAccount(String accountNumber, String userId) {
        var account = accountRepo.findById(accountNumber)
                .orElseThrow(() -> new NotFoundException(String.format(ACCOUNT_NOT_FOUND, accountNumber)));

        if (!account.getUserId().equals(userId)) {
            throw new ForbiddenException(FORBIDDEN);
        }

        return account;
    }

    private TransactionResponse persistTransaction(String accountNumber,
                                                   String userId,
                                                   BigDecimal amount,
                                                   String currency,
                                                   TransactionType type,
                                                   String reference) {
        var tx = Transaction.builder()
                .id(UUID.randomUUID().toString())
                .accountNumber(accountNumber)
                .userId(userId)
                .amount(amount)
                .currency(currency)
                .type(type)
                .reference(reference)
                .build();

        transactionRepo.save(tx);

        return TransactionResponse.from(tx);
    }
}
