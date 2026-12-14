package com.movieticket.dto;

import com.movieticket.model.enums.SeatCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SeatRequestDTO(
        @NotBlank @Size(max = 5) String rowLabel,
        @NotNull @Positive Integer seatNumber,
        @NotNull SeatCategory category,
        Boolean active) {
}
