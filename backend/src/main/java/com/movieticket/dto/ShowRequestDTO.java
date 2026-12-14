package com.movieticket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ShowRequestDTO(
        @NotNull UUID movieId,
        @NotNull UUID screenId,
        @NotNull Instant startsAt,
        @NotNull Instant endsAt,
        @NotNull @DecimalMin("0.00") BigDecimal regularPrice,
        @NotNull @DecimalMin("0.00") BigDecimal premiumPrice,
        @NotNull @DecimalMin("0.00") BigDecimal reclinerPrice,
        @Size(min = 3, max = 3) @Pattern(regexp = "[A-Z]{3}") String currency) {
}
