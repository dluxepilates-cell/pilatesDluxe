package com.pilatesdluxe.plan;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

// CHANGE: plans are rows in the DB (admin CRUD) - replaces the hardcoded INITIAL_PLANS array of the demo
@Entity
@Table(name = "plans")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "session_count", nullable = false)
    private Integer sessionCount;

    @Column(name = "validity_days", nullable = false)
    private Integer validityDays;

    // CHANGE: money stored as NUMERIC(10,2) - never floating point
    @Column(name = "price_inr", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceInr;

    @Column(length = 60)
    private String badge;

    // CHANGE: active toggle lets admins retire a plan without deleting purchased history
    @Column(nullable = false)
    private Boolean active;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
