package com.barclays.challenge.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "bank_account")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Account {
    @Id
    private String accountNumber;

    @NotNull
    private String name;
    @NotNull
    @Enumerated(EnumType.STRING)
    private AccountType accountType;

    @NotNull
    @Pattern(regexp = "\\d{2}-\\d{2}-\\d{2}", message = "sortCode must match the UK XX-XX-XX format")
    private String sortCode;

    @Column(precision = 19, scale = 2)
    private BigDecimal balance;
    private String currency;

    private String userId;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        return o instanceof Account other && accountNumber != null && accountNumber.equals(other.accountNumber);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
