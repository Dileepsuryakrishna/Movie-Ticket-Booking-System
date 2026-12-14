package com.movieticket.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpiredBookingCleanup {
    private final SeatLockService seatLockService;
    private final BookingService bookingService;

    public ExpiredBookingCleanup(SeatLockService seatLockService, BookingService bookingService) {
        this.seatLockService = seatLockService;
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${app.booking.cleanup-interval-ms:30000}")
    public void releaseExpiredReservations() {
        seatLockService.removeExpiredLocks();
        bookingService.expirePendingBookings();
    }
}
