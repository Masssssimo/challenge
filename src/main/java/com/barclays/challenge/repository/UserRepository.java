package com.barclays.challenge.repository;

import com.barclays.challenge.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmail(String email);

    // existsByEmail compiles down to a SELECT 1 — cheaper than findByEmail when we only care
    // whether the row exists.
    boolean existsByEmail(String email);
}
