package com.movieticket.repository;

import com.movieticket.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {
    Optional<Ticket> findByBookingId(UUID bookingId);
    Optional<Ticket> findByTicketCode(UUID ticketCode);
}
