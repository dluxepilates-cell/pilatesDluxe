package com.pilatesdluxe.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    // CHANGE: refresh flow resolves the user by stored token hash (sha-256 hex)
    Optional<User> findByRefreshTokenHash(String refreshTokenHash);

    // CHANGE: admin member roster - list USER accounts, optionally filtered by name/email/phone substring
    @Query("SELECT u FROM User u WHERE u.role = :role " +
            "AND (:q = '' OR LOWER(u.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
            "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%')) " +
            "OR u.phone LIKE CONCAT('%', :q, '%')) " +
            "ORDER BY u.name ASC")
    List<User> searchByRole(@Param("role") Role role, @Param("q") String q);
}
