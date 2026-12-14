package com.movieticket.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PaymentInitiateRequestDTO(@NotNull UUID bookingId) {
}
