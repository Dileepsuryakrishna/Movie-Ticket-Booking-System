package com.movieticket.dto;

import com.movieticket.model.enums.SeatCategory;

import java.util.UUID;

public record SeatResponseDTO(
        UUID id, UUID screenId, String rowLabel, Integer seatNumber, SeatCategory category, boolean active) {
}
