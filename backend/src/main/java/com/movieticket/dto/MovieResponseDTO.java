package com.movieticket.dto;

import com.movieticket.model.enums.MovieStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MovieResponseDTO(
        UUID id,
        String title,
        String description,
        Integer durationMinutes,
        String language,
        LocalDate releaseDate,
        String certification,
        String posterUrl,
        String trailerUrl,
        MovieStatus status,
        List<GenreResponseDTO> genres) {
}
