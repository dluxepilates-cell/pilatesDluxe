package com.pilatesdluxe.booking;

// CHANGE: past bookings are derived from bookingDate (date < today => completed), so only two states persist
public enum BookingStatus {
    BOOKED,
    CANCELLED
}
