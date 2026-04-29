package com.barclays.challenge.repository;

import com.barclays.challenge.entity.Account;
import com.barclays.challenge.entity.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, String> {
    List<Account> findByUserId(String userId);

    boolean existsByUserId(String userId);

    boolean existsByUserIdAndAccountType(String userId, AccountType accountType);
}
