package com.movieticket.dto;

import com.movieticket.model.enums.SeatCategory;

import java.math.BigDecimal;
import java.util.UUID;

public record ShowSeatDTO(
        UUID id,
        String rowLabel,
        int seatNumber,
        SeatCategory category,
        BigDecimal price,
        SeatAvailability availability,
        boolean lockedByCurrentUser) {
}
