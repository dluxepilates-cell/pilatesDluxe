package com.pilatesdluxe.schedule;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findAllByActiveTrueOrderByDayOfWeekAscStartTimeAsc();

    List<Schedule> findAllByOrderByIdAsc();

    boolean existsByClassTypeIgnoreCaseAndIdNot(String classType, Long id);

    // CHANGE: pessimistic row lock serialises concurrent bookings for the same slot (prevents overbooking races)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Schedule s WHERE s.id = :id")
    Optional<Schedule> lockById(@Param("id") Long id);
}
