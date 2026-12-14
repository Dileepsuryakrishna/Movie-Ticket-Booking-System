package com.movieticket.repository;

import com.movieticket.model.Payment;
import com.movieticket.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
    boolean existsByBookingIdAndStatus(UUID bookingId, PaymentStatus status);
}
