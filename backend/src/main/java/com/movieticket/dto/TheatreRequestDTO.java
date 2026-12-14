package com.movieticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TheatreRequestDTO(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 2000) String address,
        @Size(max = 30) String phoneNumber,
        @NotBlank @Size(max = 60) String timeZone,
        Boolean active) {
}
