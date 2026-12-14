package com.movieticket.dto;

import com.movieticket.model.enums.ShowStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ShowResponseDTO(
        UUID id,
        UUID movieId,
        String movieTitle,
        String moviePosterUrl,
        UUID theatreId,
        String theatreName,
        UUID screenId,
        String screenName,
        Instant startsAt,
        Instant endsAt,
        BigDecimal regularPrice,
        BigDecimal premiumPrice,
        BigDecimal reclinerPrice,
        String currency,
        ShowStatus status) {
}
