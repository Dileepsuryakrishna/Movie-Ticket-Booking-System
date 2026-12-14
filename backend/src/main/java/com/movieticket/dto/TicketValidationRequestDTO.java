package com.movieticket.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TicketValidationRequestDTO(@NotNull UUID ticketCode) {
}
