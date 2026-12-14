package com.movieticket.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record SeatLockRequestDTO(@NotNull UUID showId, @NotEmpty @Size(max = 10) List<UUID> seatIds) {
}
