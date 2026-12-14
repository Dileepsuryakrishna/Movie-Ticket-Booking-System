package com.movieticket.service;

import com.movieticket.dto.BookingCreateRequestDTO;
import com.movieticket.dto.BookingResponseDTO;
import com.movieticket.dto.UserBookingSummaryDTO;
import com.movieticket.exception.ResourceConflictException;
import com.movieticket.exception.ResourceNotFoundException;
import com.movieticket.model.Booking;
import com.movieticket.model.BookingSeat;
import com.movieticket.model.MovieShow;
import com.movieticket.model.Payment;
import com.movieticket.model.Seat;
import com.movieticket.model.SeatLock;
import com.movieticket.model.Ticket;
import com.movieticket.model.enums.BookingStatus;
import com.movieticket.model.enums.PaymentStatus;
import com.movieticket.model.enums.SeatAllocationStatus;
import com.movieticket.model.enums.SeatCategory;
import com.movieticket.model.enums.ShowStatus;
import com.movieticket.model.enums.TicketStatus;
import com.movieticket.repository.BookingRepository;
import com.movieticket.repository.BookingSeatRepository;
import com.movieticket.repository.MovieShowRepository;
import com.movieticket.repository.PaymentRepository;
import com.movieticket.repository.SeatLockRepository;
import com.movieticket.repository.SeatRepository;
import com.movieticket.repository.TicketRepository;
import com.movieticket.repository.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class BookingService {
    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final SeatLockRepository lockRepository;
    private final SeatRepository seatRepository;
    private final UserAccountRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final TicketRepository ticketRepository;
    private final MovieShowRepository showRepository;
    private final CurrentUserService currentUserService;

    public BookingService(
            BookingRepository bookingRepository,
            BookingSeatRepository bookingSeatRepository,
            SeatLockRepository lockRepository,
            SeatRepository seatRepository,
            UserAccountRepository userRepository,
            PaymentRepository paymentRepository,
            TicketRepository ticketRepository,
            MovieShowRepository showRepository,
            CurrentUserService currentUserService) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.lockRepository = lockRepository;
        this.seatRepository = seatRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.ticketRepository = ticketRepository;
        this.showRepository = showRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public BookingResponseDTO create(BookingCreateRequestDTO request) {
        UUID userId = currentUserService.requireUserId();
        MovieShow show = showRepository.findById(request.showId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));
        Instant now = Instant.now();
        if (show.getStatus() != ShowStatus.SCHEDULED || !show.getStartsAt().isAfter(now)) {
            throw new ResourceConflictException("Booking is unavailable for this show");
        }
        if (new HashSet<>(request.seatIds()).size() != request.seatIds().size()) {
            throw new ResourceConflictException("Seat list contains duplicates");
        }
        List<SeatLock> locks = lockRepository.findByLockGroupIdAndUserIdAndExpiresAtAfter(
                request.lockId(), userId, now);
        HashSet<UUID> lockedSeatIds = new HashSet<>();
        Instant expiresAt = null;
        for (SeatLock lock : locks) {
            if (!lock.getShow().getId().equals(show.getId())) {
                throw new ResourceConflictException("Seat lock belongs to a different show");
            }
            lockedSeatIds.add(lock.getSeat().getId());
            if (expiresAt == null || lock.getExpiresAt().isBefore(expiresAt)) {
                expiresAt = lock.getExpiresAt();
            }
        }
        if (!lockedSeatIds.equals(new HashSet<>(request.seatIds())) || expiresAt == null) {
            throw new ResourceConflictException("The selected seats are not held by this active lock");
        }

        List<Seat> seats = seatRepository.findAllById(request.seatIds());
        if (seats.size() != request.seatIds().size()
                || seats.stream().anyMatch(seat ->
                    !seat.isActive() || !seat.getScreen().getId().equals(show.getScreen().getId()))) {
            throw new ResourceConflictException("One or more seats do not belong to this show's screen");
        }
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setShow(show);
        booking.setBookingReference(UUID.randomUUID().toString());
        booking.setCurrency(show.getCurrency());
        booking.setLockGroupId(request.lockId());
        booking.setPaymentDeadline(expiresAt);
        BigDecimal total = seats.stream()
                .map(seat -> price(show, seat.getCategory()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        booking.setTotalAmount(total);
        booking = bookingRepository.saveAndFlush(booking);

        List<BookingSeat> bookingSeats = new ArrayList<>();
        for (Seat seat : seats) {
            BookingSeat bookingSeat = new BookingSeat();
            bookingSeat.setBooking(booking);
            bookingSeat.setShow(show);
            bookingSeat.setSeat(seat);
            bookingSeat.setPricePaid(price(show, seat.getCategory()));
            bookingSeat.setAllocationStatus(SeatAllocationStatus.HELD);
            bookingSeats.add(bookingSeat);
        }
        bookingSeatRepository.saveAll(bookingSeats);
        return toResponse(booking, bookingSeats);
    }

    public BookingResponseDTO get(UUID bookingId) {
        Booking booking = bookingRepository.findWithDetailsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        requireOwnerOrAdmin(booking);
        return toResponse(booking, bookingSeatRepository.findByBookingId(bookingId));
    }

    public Page<UserBookingSummaryDTO> myBookings(Pageable pageable) {
        return bookingRepository.findHistoryByUserId(currentUserService.requireUserId(), pageable);
    }

    @Transactional
    public BookingResponseDTO cancel(UUID bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        requireOwnerOrAdmin(booking);
        cancelBooking(booking);
        return toResponse(booking, bookingSeatRepository.findByBookingId(bookingId));
    }

    @Transactional
    public void cancelForRefund(Payment payment) {
        Booking booking = bookingRepository.findByIdForUpdate(payment.getBooking().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        requireOwnerOrAdmin(booking);
        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
            throw new ResourceConflictException("Only a successful payment can be refunded");
        }
        cancelBooking(booking);
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAmount(payment.getAmount());
        paymentRepository.save(payment);
    }

    @Transactional
    public Booking requireBookingForPayment(UUID bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        requireOwnerOrAdmin(booking);
        return booking;
    }

    @Transactional
    public boolean confirmAfterPayment(UUID bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT
                || booking.getPaymentDeadline() == null
                || !booking.getPaymentDeadline().isAfter(Instant.now())) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.saveAndFlush(booking);
            releasePendingSeats(booking);
            return false;
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.saveAndFlush(booking);
        List<BookingSeat> seats = bookingSeatRepository.findByBookingId(bookingId);
        seats.forEach(seat -> seat.setAllocationStatus(SeatAllocationStatus.CONFIRMED));
        bookingSeatRepository.saveAll(seats);
        ticketRepository.findByBookingId(bookingId).orElseGet(() -> {
            Ticket ticket = new Ticket();
            ticket.setBooking(booking);
            ticket.setTicketCode(UUID.randomUUID());
            ticket.setStatus(TicketStatus.ISSUED);
            return ticketRepository.save(ticket);
        });
        lockRepository.deleteByLockGroupIdAndUserId(booking.getLockGroupId(), booking.getUser().getId());
        return true;
    }

    @Transactional
    public void expireLockedBooking(Booking booking) {
        if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            releasePendingSeats(booking);
        }
    }

    @Transactional
    public void failPayment(UUID bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
            booking.setStatus(BookingStatus.PAYMENT_FAILED);
            bookingRepository.save(booking);
            releasePendingSeats(booking);
        }
    }

    @Transactional
    public int expirePendingBookings() {
        List<Booking> expired = bookingRepository.findExpiredPendingBookingsForUpdate(Instant.now());
        for (Booking booking : expired) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            releasePendingSeats(booking);
            for (Payment payment : paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId())) {
                if (payment.getStatus() == PaymentStatus.INITIATED || payment.getStatus() == PaymentStatus.PENDING) {
                    payment.setStatus(PaymentStatus.FAILED);
                    paymentRepository.save(payment);
                }
            }
        }
        return expired.size();
    }

    private void cancelBooking(Booking booking) {
        if (booking.getShow().getStartsAt().isBefore(Instant.now())) {
            throw new ResourceConflictException("A booking cannot be cancelled after the show has started");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return;
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT
                && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ResourceConflictException("This booking can no longer be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.saveAndFlush(booking);
        List<BookingSeat> seats = bookingSeatRepository.findByBookingId(booking.getId());
        seats.forEach(seat -> seat.setAllocationStatus(SeatAllocationStatus.RELEASED));
        bookingSeatRepository.saveAll(seats);
        ticketRepository.findByBookingId(booking.getId()).ifPresent(ticket -> ticket.setStatus(TicketStatus.VOID));
        for (Payment payment : paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId())) {
            if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
                payment.setStatus(PaymentStatus.REFUNDED);
                payment.setRefundedAmount(payment.getAmount());
                paymentRepository.save(payment);
            } else if (payment.getStatus() == PaymentStatus.PENDING
                    || payment.getStatus() == PaymentStatus.INITIATED) {
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.save(payment);
            }
        }
        lockRepository.deleteByLockGroupIdAndUserId(booking.getLockGroupId(), booking.getUser().getId());
    }

    private void releasePendingSeats(Booking booking) {
        List<BookingSeat> seats = bookingSeatRepository.findByBookingIdAndAllocationStatus(
                booking.getId(), SeatAllocationStatus.HELD);
        seats.forEach(seat -> seat.setAllocationStatus(SeatAllocationStatus.RELEASED));
        bookingSeatRepository.saveAll(seats);
        lockRepository.deleteByLockGroupIdAndUserId(booking.getLockGroupId(), booking.getUser().getId());
    }

    private void requireOwnerOrAdmin(Booking booking) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean admin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !booking.getUser().getId().equals(currentUserService.requireUserId())) {
            throw new ResourceNotFoundException("Booking not found");
        }
    }

    private BigDecimal price(MovieShow show, SeatCategory category) {
        return switch (category) {
            case REGULAR -> show.getBasePrice();
            case PREMIUM -> show.getPremiumPrice();
            case RECLINER -> show.getReclinerPrice();
        };
    }

    private BookingResponseDTO toResponse(Booking booking, List<BookingSeat> seats) {
        return new BookingResponseDTO(
                booking.getId(),
                booking.getBookingReference(),
                booking.getStatus(),
                booking.getShow().getId(),
                booking.getShow().getMovie().getTitle(),
                booking.getShow().getScreen().getTheatre().getName(),
                booking.getShow().getScreen().getName(),
                booking.getShow().getStartsAt(),
                seats.stream().map(seat -> seat.getSeat().getRowLabel() + seat.getSeat().getSeatNumber()).toList(),
                booking.getTotalAmount(),
                booking.getCurrency(),
                booking.getPaymentDeadline());
    }
}
