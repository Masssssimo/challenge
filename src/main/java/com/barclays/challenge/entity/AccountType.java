package com.barclays.challenge.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum AccountType {
    CURRENT,
    SAVINGS,
    ISA,
    JOINT,
    STUDENT;

    @JsonValue
    public String toJson() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static AccountType fromJson(String value) {
        return AccountType.valueOf(value.toUpperCase());
    }
}
