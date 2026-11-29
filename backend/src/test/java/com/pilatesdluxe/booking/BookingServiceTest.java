package com.pilatesdluxe.booking;

import com.pilatesdluxe.common.BadRequestException;
import com.pilatesdluxe.common.ConflictException;
import com.pilatesdluxe.credit.CreditStatus;
import com.pilatesdluxe.credit.UserPlanCredit;
import com.pilatesdluxe.credit.UserPlanCreditRepository;
import com.pilatesdluxe.schedule.Schedule;
import com.pilatesdluxe.schedule.ScheduleRepository;
import com.pilatesdluxe.schedule.ScheduleService;
import com.pilatesdluxe.booking.dto.BookingRequest;
import com.pilatesdluxe.booking.dto.BookingResponse;
import com.pilatesdluxe.user.User;
import com.pilatesdluxe.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// CHANGE: business-rule unit tests for the booking engine (capacity, credits, double-booking, refund)
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock BookingRepository bookingRepository;
    @Mock ScheduleRepository scheduleRepository;
    @Mock ScheduleService scheduleService;
    @Mock UserPlanCreditRepository creditRepository;
    @Mock UserRepository userRepository;
    @InjectMocks BookingService bookingService;

    private Schedule schedule;
    private LocalDate monday;
    private User member;

    @BeforeEach
    void setUp() {
        // CHANGE: pick the next Monday so the fixture date always matches the schedule's day-of-week
        monday = LocalDate.now().plusDays((8 - LocalDate.now().getDayOfWeek().getValue()) % 7 + 1);
        schedule = Schedule.builder()
                .id(1L).classType("Reformer Basics").trainerName("Ananya")
                .dayOfWeek(monday.getDayOfWeek().getValue())
                .startTime(LocalTime.of(7, 0)).durationMinutes(60)
                .capacity(5).active(true)
                .build();
        member = User.builder().id(1L).build();
    }

    private UserPlanCredit credit(int remaining, CreditStatus status) {
        return UserPlanCredit.builder()
                .id(10L).totalSessions(8).remainingSessions(remaining)
                .status(status).expiresAt(monday)
                .build();
    }

    /** Stubs the common path: slot open, capacity available, no overlapping booking, one usable credit. */
    private void stubOpenSlot(UserPlanCredit c) {
        when(scheduleRepository.lockById(1L)).thenReturn(Optional.of(schedule));
        when(bookingRepository.existsByUserIdAndScheduleIdAndBookingDateAndStatus(1L, 1L, monday, BookingStatus.BOOKED))
                .thenReturn(false);
        when(bookingRepository.countByScheduleIdAndBookingDateAndStatus(1L, monday, BookingStatus.BOOKED)).thenReturn(3L);
        when(bookingRepository.findByUserIdAndBookingDateAndStatus(1L, monday, BookingStatus.BOOKED)).thenReturn(List.of());
        when(creditRepository.lockBookableCredits(1L, monday)).thenReturn(List.of(c));
        when(userRepository.getReferenceById(1L)).thenReturn(member);
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void booksSlotAndDecrementsCredit() {
        UserPlanCredit c = credit(4, CreditStatus.ACTIVE);
        stubOpenSlot(c);

        BookingResponse response = bookingService.book(1L, new BookingRequest(1L, monday));

        assertThat(response.status()).isEqualTo("BOOKED");
        assertThat(response.schedule().classType()).isEqualTo("Reformer Basics");
        assertThat(c.getRemainingSessions()).isEqualTo(3); // CHANGE: credit consumed atomically with booking
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void exhaustsCreditAtZero() {
        UserPlanCredit c = credit(1, CreditStatus.ACTIVE);
        stubOpenSlot(c);

        bookingService.book(1L, new BookingRequest(1L, monday));

        assertThat(c.getRemainingSessions()).isZero();
        assertThat(c.getStatus()).isEqualTo(CreditStatus.EXHAUSTED); // CHANGE: bundle flips to EXHAUSTED at 0
    }

    @Test
    void rejectsWhenSlotFull() {
        when(scheduleRepository.lockById(1L)).thenReturn(Optional.of(schedule));
        when(bookingRepository.existsByUserIdAndScheduleIdAndBookingDateAndStatus(1L, 1L, monday, BookingStatus.BOOKED))
                .thenReturn(false);
        when(bookingRepository.countByScheduleIdAndBookingDateAndStatus(1L, monday, BookingStatus.BOOKED)).thenReturn(5L);

        assertThatThrownBy(() -> bookingService.book(1L, new BookingRequest(1L, monday)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("full");
        verify(bookingRepository, never()).save(any()); // CHANGE: no write on failure path
    }

    @Test
    void rejectsDuplicateBookingForSameSlot() {
        when(scheduleRepository.lockById(1L)).thenReturn(Optional.of(schedule));
        when(bookingRepository.existsByUserIdAndScheduleIdAndBookingDateAndStatus(1L, 1L, monday, BookingStatus.BOOKED))
                .thenReturn(true);

        assertThatThrownBy(() -> bookingService.book(1L, new BookingRequest(1L, monday)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already booked");
    }

    @Test
    void rejectsWhenNoUsableCredit() {
        when(scheduleRepository.lockById(1L)).thenReturn(Optional.of(schedule));
        when(bookingRepository.existsByUserIdAndScheduleIdAndBookingDateAndStatus(1L, 1L, monday, BookingStatus.BOOKED))
                .thenReturn(false);
        when(bookingRepository.countByScheduleIdAndBookingDateAndStatus(1L, monday, BookingStatus.BOOKED)).thenReturn(0L);
        when(bookingRepository.findByUserIdAndBookingDateAndStatus(1L, monday, BookingStatus.BOOKED)).thenReturn(List.of());
        when(creditRepository.lockBookableCredits(1L, monday)).thenReturn(List.of());

        assertThatThrownBy(() -> bookingService.book(1L, new BookingRequest(1L, monday)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("credits");
    }

    @Test
    void cancelRefundsCreditAndRestoresStatus() {
        UserPlanCredit c = credit(0, CreditStatus.EXHAUSTED);
        Booking booking = Booking.builder()
                .id(5L).user(member).schedule(schedule).creditId(10L).bookingDate(monday.plusDays(1))
                .status(BookingStatus.BOOKED)
                .build();
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(creditRepository.findById(10L)).thenReturn(Optional.of(c));

        BookingResponse response = bookingService.cancel(1L, 5L);

        assertThat(response.status()).isEqualTo("CANCELLED");
        assertThat(c.getRemainingSessions()).isEqualTo(1); // CHANGE: cancelled session returns to the bundle
        assertThat(c.getStatus()).isEqualTo(CreditStatus.ACTIVE);
    }

    @Test
    void cancelIsForbiddenForOtherMembersBooking() {
        // CHANGE: ownership check - member 2 trying to cancel member 1's booking gets a 404, not the booking
        Booking booking = Booking.builder()
                .id(7L).user(member).creditId(10L).bookingDate(monday.plusDays(1)).status(BookingStatus.BOOKED)
                .build();
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancel(99L, 7L))
                .isInstanceOf(com.pilatesdluxe.common.ResourceNotFoundException.class);
    }

    @Test
    void cancelRejectsPastBooking() {
        Booking booking = Booking.builder()
                .id(6L).user(member).creditId(10L).bookingDate(monday.minusDays(10)).status(BookingStatus.BOOKED)
                .build();
        when(bookingRepository.findById(6L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancel(1L, 6L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Past");
    }
}
