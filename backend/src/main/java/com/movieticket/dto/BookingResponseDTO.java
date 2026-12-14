package com.movieticket.dto;

import com.movieticket.model.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BookingResponseDTO(
        UUID id,
        String bookingReference,
        BookingStatus status,
        UUID showId,
        String movieName,
        String theatreName,
        String screenName,
        Instant showDateTime,
        List<String> seats,
        BigDecimal totalAmount,
        String currency,
        Instant paymentDeadline) {
}
