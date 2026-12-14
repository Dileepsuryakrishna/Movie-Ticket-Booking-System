package com.movieticket.dto;

import com.movieticket.model.enums.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentResponseDTO(
        UUID id,
        UUID bookingId,
        BigDecimal amount,
        BigDecimal refundedAmount,
        String currency,
        String provider,
        String providerReference,
        PaymentStatus status) {
}
