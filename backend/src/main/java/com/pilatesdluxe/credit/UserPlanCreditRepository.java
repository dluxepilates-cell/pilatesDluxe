package com.pilatesdluxe.credit;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface UserPlanCreditRepository extends JpaRepository<UserPlanCredit, Long> {

    List<UserPlanCredit> findByUserIdOrderByPurchasedAtDesc(Long userId);

    boolean existsByPlanId(Long planId);

    // CHANGE: admin roster - fetch all active bundles (with plan names) for a batch of members in one query
    @Query("SELECT c FROM UserPlanCredit c JOIN FETCH c.plan WHERE c.user.id IN :userIds AND c.status = 'ACTIVE'")
    List<UserPlanCredit> findActiveWithPlanForUsers(@Param("userIds") List<Long> userIds);

    // CHANGE: row-locked selection of the earliest-expiring usable credit so concurrent bookings cannot double-spend
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM UserPlanCredit c WHERE c.user.id = :userId AND c.status = 'ACTIVE' " +
            "AND c.remainingSessions > 0 AND c.expiresAt >= :date ORDER BY c.expiresAt ASC, c.id ASC")
    List<UserPlanCredit> lockBookableCredits(@Param("userId") Long userId, @Param("date") LocalDate date);

    // CHANGE: hourly sweep flips past bundles to EXPIRED so dashboards show truthful status
    @Modifying
    @Query("UPDATE UserPlanCredit c SET c.status = 'EXPIRED', c.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE c.status = 'ACTIVE' AND c.expiresAt < :today")
    int markExpired(@Param("today") LocalDate today);
}
