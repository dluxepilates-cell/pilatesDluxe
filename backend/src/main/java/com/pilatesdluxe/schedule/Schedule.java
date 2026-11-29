package com.pilatesdluxe.schedule;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalTime;

// CHANGE: weekly class schedule stored in DB (class type, trainer, day, time, capacity) - replaces demo's fixed slots
@Entity
@Table(name = "schedules")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // CHANGE: e.g. "Reformer Basics", "Core Sculpt" - free text so admins can invent class types
    @Column(name = "class_type", nullable = false, length = 120)
    private String classType;

    @Column(name = "trainer_name", nullable = false, length = 120)
    private String trainerName;

    // CHANGE: ISO day-of-week 1=Monday ... 7=Sunday (validated by DB CHECK)
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private Boolean active;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public LocalTime getEndTime() {
        return startTime.plusMinutes(durationMinutes);
    }
}
