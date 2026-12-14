package com.movieticket.dto;

import com.movieticket.model.enums.BookingStatus;
import com.movieticket.model.enums.TicketStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record UserBookingSummaryDTO(
        UUID bookingId,
        String bookingReference,
        String movieName,
        String theatreName,
        Instant showDateTime,
        long seatCount,
        BigDecimal amount,
        String currency,
        BookingStatus bookingStatus,
        UUID ticketCode,
        TicketStatus ticketStatus) {
}
