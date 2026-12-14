package com.movieticket.dto;

import java.util.UUID;

public record TheatreResponseDTO(
        UUID id, String name, String city, String address, String phoneNumber, String timeZone, boolean active) {
}
