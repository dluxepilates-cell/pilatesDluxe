package com.pilatesdluxe.credit;

import com.pilatesdluxe.plan.Plan;
import com.pilatesdluxe.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

// CHANGE: purchased plan instance tracking remaining sessions + expiry (replaces demo's userMembership state)
@Entity
@Table(name = "user_plan_credits")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserPlanCredit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // CHANGE: plan snapshot taken at purchase time (pricePaid) so later price edits never affect past buyers
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @Column(name = "total_sessions", nullable = false)
    private Integer totalSessions;

    @Column(name = "remaining_sessions", nullable = false)
    private Integer remainingSessions;

    @Column(name = "price_paid", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePaid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditStatus status;

    @Column(name = "purchased_at", nullable = false)
    private Instant purchasedAt;

    // CHANGE: expiresAt is inclusive - usable for bookings on that date
    @Column(name = "expires_at", nullable = false)
    private LocalDate expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
