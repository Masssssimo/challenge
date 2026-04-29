package com.barclays.challenge.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TransactionType {
    DEPOSIT,
    WITHDRAWAL;

    @JsonValue
    public String toJson() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static TransactionType fromJson(String value) {
        return TransactionType.valueOf(value.toUpperCase());
    }
}
