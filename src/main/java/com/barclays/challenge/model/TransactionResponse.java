package com.barclays.challenge.model;

import com.barclays.challenge.entity.Transaction;
import com.barclays.challenge.entity.TransactionType;

import java.math.BigDecimal;

public record TransactionResponse(
    String id,
    String accountNumber,
    String userId,
    BigDecimal amount,
    String currency,
    TransactionType type,
    String reference
) {
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getAccountNumber(),
                tx.getUserId(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getType(),
                tx.getReference()
        );
    }
}
