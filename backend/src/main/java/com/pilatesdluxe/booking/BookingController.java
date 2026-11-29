package com.pilatesdluxe.booking;

import com.pilatesdluxe.booking.dto.BookingRequest;
import com.pilatesdluxe.booking.dto.BookingResponse;
import com.pilatesdluxe.security.SecurityUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Bookings")
@RestController
@RequestMapping("/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "Book a class slot using a session credit (authenticated)")
    @PostMapping
    public ResponseEntity<BookingResponse> book(@AuthenticationPrincipal SecurityUser principal,
                                                @Valid @RequestBody BookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.book(principal.getId(), request));
    }

    @Operation(summary = "My upcoming bookings (bookingDate >= today)")
    @GetMapping("/me")
    public List<BookingResponse> myUpcoming(@AuthenticationPrincipal SecurityUser principal) {
        return bookingService.upcoming(principal.getId());
    }

    @Operation(summary = "My booking history (past + cancelled)")
    @GetMapping("/me/history")
    public List<BookingResponse> myHistory(@AuthenticationPrincipal SecurityUser principal) {
        return bookingService.history(principal.getId());
    }

    @Operation(summary = "Cancel a booking and refund the session credit")
    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal SecurityUser principal, @PathVariable Long id) {
        return bookingService.cancel(principal.getId(), id);
    }
}
