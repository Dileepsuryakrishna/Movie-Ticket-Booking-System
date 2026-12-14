package com.movieticket.dto;

import com.movieticket.model.enums.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UserStatusRequestDTO(@NotNull UserStatus status) {
}
