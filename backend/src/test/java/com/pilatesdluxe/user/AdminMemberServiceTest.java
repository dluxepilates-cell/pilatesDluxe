package com.pilatesdluxe.user;

import com.pilatesdluxe.booking.BookingRepository;
import com.pilatesdluxe.booking.BookingService;
import com.pilatesdluxe.common.ResourceNotFoundException;
import com.pilatesdluxe.credit.UserPlanCredit;
import com.pilatesdluxe.credit.UserPlanCreditRepository;
import com.pilatesdluxe.plan.Plan;
import com.pilatesdluxe.user.dto.AdminMemberDetailResponse;
import com.pilatesdluxe.user.dto.AdminMemberResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

// CHANGE: unit tests for the admin member roster (status derivation + aggregation, none existed before)
@ExtendWith(MockitoExtension.class)
class AdminMemberServiceTest {

    @Mock UserRepository userRepository;
    @Mock UserPlanCreditRepository creditRepository;
    @Mock BookingRepository bookingRepository;
    @Mock BookingService bookingService;
    @InjectMocks AdminMemberService adminMemberService;

    private User member1;
    private User member2;
    private Plan plan;

    @BeforeEach
    void setUp() {
        member1 = User.builder().id(1L).name("Ananya Sharma").email("ananya@test.in").phone("9811244019").build();
        member2 = User.builder().id(2L).name("Riya Kapoor").email("riya@test.in").phone(null).build();
        plan = Plan.builder().id(5L).name("Signature Core Sculpt").build();
    }

    private UserPlanCredit activeCredit(int remaining, LocalDate expiresAt) {
        // CHANGE: builder-backed fixture - user/plan are plain objects so lazy associations resolve in tests
        return UserPlanCredit.builder()
                .id(10L).user(member1).plan(plan)
                .totalSessions(8).remainingSessions(remaining)
                .status(com.pilatesdluxe.credit.CreditStatus.ACTIVE)
                .expiresAt(expiresAt)
                .build();
    }

    @Test
    void rosterFlagsExpiringSoonWithinSevenDays() {
        when(userRepository.searchByRole(Role.USER, "")).thenReturn(List.of(member1));
        when(creditRepository.findActiveWithPlanForUsers(anyList()))
                .thenReturn(List.of(activeCredit(3, LocalDate.now().plusDays(3))));
        when(bookingRepository.countUpcomingBookingsByUser(any(LocalDate.class))).thenReturn(List.of());

        List<AdminMemberResponse> roster = adminMemberService.listMembers("");

        assertThat(roster).hasSize(1);
        AdminMemberResponse row = roster.get(0);
        assertThat(row.status()).isEqualTo("EXPIRING_SOON"); // CHANGE: expiry alert threshold is 7 days
        assertThat(row.planName()).isEqualTo("Signature Core Sculpt");
        assertThat(row.remainingSessions()).isEqualTo(3);
        assertThat(row.upcomingCount()).isZero();
    }

    @Test
    void rosterMarksMembersWithoutUsableCredits() {
        when(userRepository.searchByRole(Role.USER, "")).thenReturn(List.of(member2));
        when(creditRepository.findActiveWithPlanForUsers(anyList())).thenReturn(List.of());
        when(bookingRepository.countUpcomingBookingsByUser(any(LocalDate.class))).thenReturn(List.of());

        List<AdminMemberResponse> roster = adminMemberService.listMembers("");

        assertThat(roster.get(0).status()).isEqualTo("NO_CREDITS");
        assertThat(roster.get(0).planName()).isNull();
        assertThat(roster.get(0).remainingSessions()).isZero();
    }

    @Test
    void rosterAggregatesMultipleBundlesAndUpcomingCounts() {
        when(userRepository.searchByRole(Role.USER, "")).thenReturn(List.of(member1));
        // CHANGE: two usable bundles - remaining sessions sum and earliest expiry drive the row
        when(creditRepository.findActiveWithPlanForUsers(anyList()))
                .thenReturn(List.of(activeCredit(2, LocalDate.now().plusDays(20)),
                        activeCredit(5, LocalDate.now().plusDays(10))));
        lenient().when(bookingRepository.countUpcomingBookingsByUser(any(LocalDate.class)))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 2L}));

        AdminMemberResponse row = adminMemberService.listMembers("").get(0);

        assertThat(row.status()).isEqualTo("ACTIVE");
        assertThat(row.activeCredits()).isEqualTo(2);
        assertThat(row.remainingSessions()).isEqualTo(7); // 2 + 5
        assertThat(row.expiresAt()).isEqualTo(LocalDate.now().plusDays(10)); // earliest wins (FIFO usage)
        assertThat(row.upcomingCount()).isEqualTo(2);
    }

    @Test
    void memberDetailCombinesCreditsAndBookings() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(member1));
        when(creditRepository.findByUserIdOrderByPurchasedAtDesc(1L)).thenReturn(List.of());
        when(bookingService.upcoming(1L)).thenReturn(List.of());
        when(bookingService.history(1L)).thenReturn(List.of());

        AdminMemberDetailResponse detail = adminMemberService.getMemberDetail(1L);

        assertThat(detail.name()).isEqualTo("Ananya Sharma");
        assertThat(detail.credits()).isEmpty();
        assertThat(detail.upcomingBookings()).isEmpty();
        assertThat(detail.history()).isEmpty();
    }

    @Test
    void detailThrowsForUnknownMember() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminMemberService.getMemberDetail(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
