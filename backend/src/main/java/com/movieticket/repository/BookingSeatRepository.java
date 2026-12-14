package com.movieticket.repository;

import com.movieticket.model.BookingSeat;
import com.movieticket.model.enums.SeatAllocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, UUID> {
    List<BookingSeat> findByShowIdAndAllocationStatus(UUID showId, SeatAllocationStatus status);
    List<BookingSeat> findByBookingId(UUID bookingId);
}
