package com.pilatesdluxe.booking;

import com.pilatesdluxe.common.BadRequestException;
import com.pilatesdluxe.common.ConflictException;
import com.pilatesdluxe.common.ResourceNotFoundException;
import com.pilatesdluxe.credit.CreditStatus;
import com.pilatesdluxe.credit.UserPlanCredit;
import com.pilatesdluxe.credit.UserPlanCreditRepository;
import com.pilatesdluxe.schedule.Schedule;
import com.pilatesdluxe.schedule.ScheduleRepository;
import com.pilatesdluxe.schedule.ScheduleService;
import com.pilatesdluxe.booking.dto.BookingRequest;
import com.pilatesdluxe.booking.dto.BookingResponse;
import com.pilatesdluxe.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

// CHANGE: the real booking engine - replaces the demo's client-side reformer-bed state mutation
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ScheduleRepository scheduleRepository;
    private final ScheduleService scheduleService;
    private final UserPlanCreditRepository creditRepository;
    private final UserRepository userRepository;

    @Transactional
    public BookingResponse book(Long userId, BookingRequest request) {
        LocalDate date = request.bookingDate();

        // CHANGE: pessimistic lock on the schedule row serialises concurrent bookings of the same slot (no overbooking)
        Schedule schedule = scheduleRepository.lockById(request.scheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + request.scheduleId()));
        scheduleService.validateBookable(schedule, date);

        // CHANGE: explicit duplicate-slot guard (DB partial unique index is the second line of defence)
        if (bookingRepository.existsByUserIdAndScheduleIdAndBookingDateAndStatus(
                userId, schedule.getId(), date, BookingStatus.BOOKED)) {
            throw new ConflictException("You have already booked this slot");
        }

        long booked = bookingRepository.countByScheduleIdAndBookingDateAndStatus(schedule.getId(), date, BookingStatus.BOOKED);
        if (booked >= schedule.getCapacity()) {
            throw new ConflictException("This slot is full");
        }

        checkOverlap(userId, date, schedule);

        // CHANGE: row-locked earliest-expiring credit is consumed first (FIFO expiry, no double-spend)
        List<UserPlanCredit> usable = creditRepository.lockBookableCredits(userId, date);
        if (usable.isEmpty()) {
            throw new BadRequestException("No active session credits - purchase a plan to start booking");
        }
        UserPlanCredit credit = usable.get(0);
        credit.setRemainingSessions(credit.getRemainingSessions() - 1);
        if (credit.getRemainingSessions() == 0) {
            credit.setStatus(CreditStatus.EXHAUSTED); // CHANGE: bundle lifecycle moves to EXHAUSTED at zero
        }

        Booking booking = Booking.builder()
                .user(userRepository.getReferenceById(userId))
                .schedule(schedule)
                .creditId(credit.getId())
                .bookingDate(date)
                .status(BookingStatus.BOOKED)
                .build();
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        // CHANGE: ownership check returns 404 (never reveals other members' bookings)
        if (!booking.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Booking not found: " + bookingId);
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("This booking is already cancelled");
        }
        if (booking.getBookingDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Past bookings cannot be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(java.time.Instant.now());

        // CHANGE: credit refund keeps cancelled sessions usable again (within the bundle's validity)
        if (booking.getCreditId() != null) {
            creditRepository.findById(booking.getCreditId()).ifPresent(credit -> {
                if (credit.getStatus() != CreditStatus.EXPIRED && !credit.getExpiresAt().isBefore(LocalDate.now())) {
                    credit.setRemainingSessions(Math.min(credit.getTotalSessions(), credit.getRemainingSessions() + 1));
                    if (credit.getStatus() == CreditStatus.EXHAUSTED) {
                        credit.setStatus(CreditStatus.ACTIVE);
                    }
                }
            });
        }
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> upcoming(Long userId) {
        return bookingRepository.findUpcoming(userId, LocalDate.now()).stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> history(Long userId) {
        return bookingRepository.findHistory(userId, LocalDate.now()).stream().map(BookingResponse::from).toList();
    }

    // CHANGE: same member cannot hold two overlapping classes on the same date
    private void checkOverlap(Long userId, LocalDate date, Schedule schedule) {
        for (Booking existing : bookingRepository.findByUserIdAndBookingDateAndStatus(userId, date, BookingStatus.BOOKED)) {
            Schedule other = existing.getSchedule();
            boolean overlaps = schedule.getStartTime().isBefore(other.getEndTime())
                    && other.getStartTime().isBefore(schedule.getEndTime());
            if (overlaps) {
                throw new ConflictException("You already have an overlapping class booking on this date");
            }
        }
    }
}
