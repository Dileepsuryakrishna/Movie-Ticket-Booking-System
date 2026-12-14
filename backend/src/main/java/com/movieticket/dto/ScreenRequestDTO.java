package com.movieticket.dto;

import com.movieticket.model.enums.ScreenType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ScreenRequestDTO(
        @NotBlank @Size(max = 80) String name,
        @NotNull ScreenType screenType,
        Boolean active) {
}
