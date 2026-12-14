package com.movieticket.repository;

import com.movieticket.model.Booking;
import com.movieticket.dto.UserBookingSummaryDTO;
import com.movieticket.model.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    Optional<Booking> findByBookingReference(String bookingReference);
    List<Booking> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Page<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(BookingStatus status);
    List<Booking> findByStatusAndPaymentDeadlineBefore(BookingStatus status, java.time.Instant deadline);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") UUID id);

    @EntityGraph(attributePaths = {"show", "show.movie", "show.screen", "show.screen.theatre"})
    Optional<Booking> findWithDetailsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select b from Booking b
            where b.status = com.movieticket.model.enums.BookingStatus.PENDING_PAYMENT
              and b.paymentDeadline <= :now
            """)
    List<Booking> findExpiredPendingBookingsForUpdate(@Param("now") java.time.Instant now);

    @Query(
            value = """
                    select new com.movieticket.dto.UserBookingSummaryDTO(
                        b.id, b.bookingReference, m.title, t.name, s.startsAt,
                        count(bs.id), b.totalAmount, b.currency, b.status,
                        ticket.ticketCode, ticket.status
                    )
                    from Booking b
                    join b.show s
                    join s.movie m
                    join s.screen screen
                    join screen.theatre t
                    left join BookingSeat bs on bs.booking = b
                    left join Ticket ticket on ticket.booking = b
                    where b.user.id = :userId
                    group by b.id, b.bookingReference, m.title, t.name, s.startsAt,
                        b.totalAmount, b.currency, b.status, ticket.ticketCode, ticket.status
                    """,
            countQuery = "select count(b) from Booking b where b.user.id = :userId")
    Page<UserBookingSummaryDTO> findHistoryByUserId(@Param("userId") UUID userId, Pageable pageable);
}
