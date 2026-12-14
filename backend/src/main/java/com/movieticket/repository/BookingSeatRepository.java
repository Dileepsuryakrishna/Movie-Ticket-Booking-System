package com.movieticket.repository;

import com.movieticket.model.BookingSeat;
import com.movieticket.model.enums.SeatAllocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, UUID> {
    List<BookingSeat> findByShowIdAndAllocationStatus(UUID showId, SeatAllocationStatus status);
    List<BookingSeat> findByBookingId(UUID bookingId);
    List<BookingSeat> findByBookingIdAndAllocationStatus(UUID bookingId, SeatAllocationStatus status);

    @Query("select bs from BookingSeat bs join fetch bs.booking where bs.show.id = :showId")
    List<BookingSeat> findAllByShowIdWithBooking(@Param("showId") UUID showId);
}
