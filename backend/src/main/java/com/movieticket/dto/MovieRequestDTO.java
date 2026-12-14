package com.movieticket.dto;

import com.movieticket.model.enums.MovieStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record MovieRequestDTO(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10000) String description,
        @NotNull @Positive Integer durationMinutes,
        @NotBlank @Size(max = 60) String language,
        LocalDate releaseDate,
        @Size(max = 20) String certification,
        @Size(max = 2048) @Pattern(regexp = "^(https?://[^\\s]+)?$") String posterUrl,
        @Size(max = 2048) @Pattern(regexp = "^(https?://[^\\s]+)?$") String trailerUrl,
        MovieStatus status,
        Set<UUID> genreIds) {
}
