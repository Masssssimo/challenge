package com.barclays.challenge.model;

import com.barclays.challenge.entity.Account;
import com.barclays.challenge.entity.AccountType;

import java.math.BigDecimal;

public record AccountResponse(
    String accountNumber,
    String sortCode,
    String name,
    AccountType accountType,
    BigDecimal balance,
    String currency,
    String userId
) {
    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getAccountNumber(),
                account.getSortCode(),
                account.getName(),
                account.getAccountType(),
                account.getBalance(),
                account.getCurrency(),
                account.getUserId()
        );
    }
}
