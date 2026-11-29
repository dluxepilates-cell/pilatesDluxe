package com.pilatesdluxe.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    // CHANGE: refresh flow resolves the user by stored token hash (sha-256 hex)
    Optional<User> findByRefreshTokenHash(String refreshTokenHash);
}
