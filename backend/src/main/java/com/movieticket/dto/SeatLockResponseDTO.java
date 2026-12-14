package com.movieticket.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SeatLockResponseDTO(UUID lockId, UUID showId, List<UUID> seatIds, Instant expiresAt) {
}
