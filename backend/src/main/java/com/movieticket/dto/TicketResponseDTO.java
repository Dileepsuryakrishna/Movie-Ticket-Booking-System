package com.movieticket.dto;

import com.movieticket.model.enums.TicketStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TicketResponseDTO(
        UUID id,
        UUID ticketCode,
        TicketStatus status,
        String bookingReference,
        String movieName,
        String theatreName,
        String screenName,
        Instant showDateTime,
        List<String> seats,
        BigDecimal amount,
        String currency,
        Instant issuedAt,
        Instant validatedAt) {
}
