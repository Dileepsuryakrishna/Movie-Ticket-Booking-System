package com.movieticket.dto;

import com.movieticket.model.enums.ScreenType;

import java.util.UUID;

public record ScreenResponseDTO(UUID id, UUID theatreId, String name, ScreenType screenType, boolean active) {
}
