package com.pilatesdluxe.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // CHANGE: hot-path count powering the capacity check
    long countByScheduleIdAndBookingDateAndStatus(Long scheduleId, LocalDate bookingDate, BookingStatus status);

    boolean existsByScheduleId(Long scheduleId);

    boolean existsByUserIdAndScheduleIdAndBookingDateAndStatus(Long userId, Long scheduleId,
                                                              LocalDate bookingDate, BookingStatus status);

    // CHANGE: JOIN FETCH so the overlap check in BookingService reads schedules without lazy-loading N+1
    @Query("SELECT b FROM Booking b JOIN FETCH b.schedule WHERE b.user.id = :userId " +
            "AND b.bookingDate = :date AND b.status = :status")
    List<Booking> findByUserIdAndBookingDateAndStatus(@Param("userId") Long userId,
                                                      @Param("date") LocalDate bookingDate,
                                                      @Param("status") BookingStatus status);

    // CHANGE: JOIN FETCH avoids N+1 when listing bookings with their schedule
    @Query("SELECT b FROM Booking b JOIN FETCH b.schedule WHERE b.user.id = :userId AND b.status = 'BOOKED' " +
            "AND b.bookingDate >= :today ORDER BY b.bookingDate ASC, b.schedule.startTime ASC")
    List<Booking> findUpcoming(@Param("userId") Long userId, @Param("today") LocalDate today);

    @Query("SELECT b FROM Booking b JOIN FETCH b.schedule WHERE b.user.id = :userId " +
            "AND (b.status = 'CANCELLED' OR b.bookingDate < :today) " +
            "ORDER BY b.bookingDate DESC, b.schedule.startTime DESC")
    List<Booking> findHistory(@Param("userId") Long userId, @Param("today") LocalDate today);
}
