package com.barclays.challenge.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.barclays.challenge.util.SortCodes;

import com.barclays.challenge.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.barclays.challenge.model.AccountResponse;
import com.barclays.challenge.exception.ForbiddenException;
import com.barclays.challenge.exception.NotFoundException;
import com.barclays.challenge.entity.Account;
import com.barclays.challenge.entity.AccountType;
import com.barclays.challenge.repository.AccountRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {
    private static final String ACCOUNT_NOT_FOUND = "Account not found %s";
    private static final String FORBIDDEN = "Forbidden";
    private static final String DUPLICATE_TYPE = "User already has an account of type %s";

    private final AccountRepository accountRepo;

    public AccountResponse createAccount(String userId, String name, AccountType accountType) {
        if (accountRepo.existsByUserIdAndAccountType(userId, accountType)) {
            throw new ConflictException(String.format(DUPLICATE_TYPE, accountType));
        }

        var account = Account.builder()
                .accountNumber(UUID.randomUUID().toString())
                .name(name)
                .accountType(accountType)
                .sortCode(SortCodes.random())
                .userId(userId)
                .balance(BigDecimal.ZERO)
                .build();

        accountRepo.save(account);

        return AccountResponse.from(account);
    }

    public List<AccountResponse> listAccounts(String userId) {
        return accountRepo.findByUserId(userId).stream()
                .map(AccountResponse::from)
                .toList();
    }

    public AccountResponse getAccount(String accountNumber, String userId) {
        var account = accountRepo.findById(accountNumber)
                .orElseThrow(() -> new NotFoundException(String.format(ACCOUNT_NOT_FOUND, accountNumber)));

        if (!account.getUserId().equals(userId)) {
            throw new ForbiddenException(FORBIDDEN);
        }

        return AccountResponse.from(account);
    }

    public AccountResponse updateAccount(String accountNumber, String name, AccountType accountType, String userId) {
        var existing = accountRepo.findById(accountNumber)
                .orElseThrow(() -> new NotFoundException(String.format(ACCOUNT_NOT_FOUND, accountNumber)));

        if (!existing.getUserId().equals(userId)) {
            throw new ForbiddenException(FORBIDDEN);
        }

        if (existing.getAccountType() != accountType && accountRepo.existsByUserIdAndAccountType(userId, accountType)) {
            throw new ConflictException(String.format(DUPLICATE_TYPE, accountType));
        }

        var updated = existing.toBuilder()
                .name(name)
                .accountType(accountType)
                .build();

        accountRepo.save(updated);

        return AccountResponse.from(updated);
    }

    public void deleteAccount(String accountNumber, String userId) {
        var account = accountRepo.findById(accountNumber)
                .orElseThrow(() -> new NotFoundException(String.format(ACCOUNT_NOT_FOUND, accountNumber)));

        if (!account.getUserId().equals(userId)) {
            throw new ForbiddenException(FORBIDDEN);
        }

        accountRepo.delete(account);
    }
}
