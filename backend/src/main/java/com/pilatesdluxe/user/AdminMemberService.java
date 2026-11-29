package com.pilatesdluxe.user;

import com.pilatesdluxe.booking.BookingRepository;
import com.pilatesdluxe.booking.BookingService;
import com.pilatesdluxe.booking.dto.BookingResponse;
import com.pilatesdluxe.common.ResourceNotFoundException;
import com.pilatesdluxe.credit.UserPlanCredit;
import com.pilatesdluxe.credit.UserPlanCreditRepository;
import com.pilatesdluxe.credit.dto.CreditResponse;
import com.pilatesdluxe.user.dto.AdminMemberDetailResponse;
import com.pilatesdluxe.user.dto.AdminMemberResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// CHANGE: staff-facing member directory - who is on which plan, sessions left, expiry alerts, bookings
@Service
@RequiredArgsConstructor
public class AdminMemberService {

    // CHANGE: bundles expiring within this window are flagged EXPIRING_SOON (demo used 2 days; 7 gives staff lead time)
    static final long EXPIRING_SOON_DAYS = 7;

    private final UserRepository userRepository;
    private final UserPlanCreditRepository creditRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;

    @Transactional(readOnly = true)
    public List<AdminMemberResponse> listMembers(String search) {
        String q = search == null ? "" : search.trim();
        List<User> members = userRepository.searchByRole(Role.USER, q);
        if (members.isEmpty()) {
            return List.of();
        }
        List<Long> ids = members.stream().map(User::getId).toList();
        LocalDate today = LocalDate.now();

        // CHANGE: two grouped queries instead of N+1 per member
        Map<Long, List<UserPlanCredit>> creditsByUser = creditRepository.findActiveWithPlanForUsers(ids)
                .stream()
                .filter(c -> !c.getExpiresAt().isBefore(today)) // exclude bundles the sweep has not marked yet
                .collect(Collectors.groupingBy(c -> c.getUser().getId()));
        Map<Long, Long> upcomingByUser = bookingRepository.countUpcomingBookingsByUser(today)
                .stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));

        return members.stream()
                .map(u -> toResponse(u, creditsByUser.getOrDefault(u.getId(), List.of()),
                        upcomingByUser.getOrDefault(u.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminMemberDetailResponse getMemberDetail(Long memberId) {
        User member = userRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found: " + memberId));
        // CHANGE: reuse the member-facing queries so admin and member always see identical data
        List<CreditResponse> credits = creditRepository.findByUserIdOrderByPurchasedAtDesc(memberId)
                .stream().map(CreditResponse::from).toList();
        List<BookingResponse> upcoming = bookingService.upcoming(memberId);
        List<BookingResponse> history = bookingService.history(memberId);
        return new AdminMemberDetailResponse(member.getId(), member.getName(), member.getEmail(),
                member.getPhone(), member.getCreatedAt(), credits, upcoming, history);
    }

    private AdminMemberResponse toResponse(User member, List<UserPlanCredit> usableCredits, Long upcomingCount) {
        // CHANGE: earliest-expiring bundle drives the display (matches the booking engine's FIFO credit usage)
        UserPlanCredit next = usableCredits.stream()
                .min(java.util.Comparator.comparing(UserPlanCredit::getExpiresAt)
                        .thenComparing(UserPlanCredit::getId))
                .orElse(null);
        int remaining = usableCredits.stream().mapToInt(UserPlanCredit::getRemainingSessions).sum();

        String status;
        if (next == null) {
            status = "NO_CREDITS";
        } else if (ChronoUnit.DAYS.between(LocalDate.now(), next.getExpiresAt()) <= EXPIRING_SOON_DAYS) {
            status = "EXPIRING_SOON";
        } else {
            status = "ACTIVE";
        }

        return new AdminMemberResponse(member.getId(), member.getName(), member.getEmail(), member.getPhone(),
                member.getCreatedAt(),
                next != null ? next.getPlan().getName() : null,
                remaining,
                usableCredits.size(),
                next != null ? next.getExpiresAt() : null,
                status,
                upcomingCount);
    }
}
