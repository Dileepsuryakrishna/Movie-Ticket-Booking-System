package com.movieticket.repository;

import com.movieticket.model.Payment;
import com.movieticket.model.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
    boolean existsByBookingIdAndStatus(UUID bookingId, PaymentStatus status);
    List<Payment> findByBookingIdAndStatusInOrderByCreatedAtDesc(
            UUID bookingId, Collection<PaymentStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            select coalesce(sum(p.amount - p.refundedAmount), 0) from Payment p
            where p.status in (com.movieticket.model.enums.PaymentStatus.SUCCEEDED,
                               com.movieticket.model.enums.PaymentStatus.PARTIALLY_REFUNDED)
            """)
    BigDecimal sumCapturedRevenue();
}
