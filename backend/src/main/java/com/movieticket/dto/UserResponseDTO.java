package com.movieticket.dto;

import com.movieticket.model.enums.UserRole;
import com.movieticket.model.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserResponseDTO(
        UUID id,
        String fullName,
        String email,
        String phoneNumber,
        String profileImageUrl,
        UserRole role,
        UserStatus status,
        Instant createdAt) {
}
