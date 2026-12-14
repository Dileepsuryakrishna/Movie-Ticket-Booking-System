package com.movieticket.service;

import com.movieticket.dto.SeatAvailability;
import com.movieticket.dto.SeatLockRequestDTO;
import com.movieticket.dto.SeatLockResponseDTO;
import com.movieticket.dto.ShowSeatDTO;
import com.movieticket.exception.ResourceConflictException;
import com.movieticket.exception.ResourceNotFoundException;
import com.movieticket.model.BookingSeat;
import com.movieticket.model.MovieShow;
import com.movieticket.model.Seat;
import com.movieticket.model.SeatLock;
import com.movieticket.model.UserAccount;
import com.movieticket.model.enums.BookingStatus;
import com.movieticket.model.enums.SeatAllocationStatus;
import com.movieticket.model.enums.SeatCategory;
import com.movieticket.model.enums.ShowStatus;
import com.movieticket.repository.BookingSeatRepository;
import com.movieticket.repository.MovieShowRepository;
import com.movieticket.repository.SeatLockRepository;
import com.movieticket.repository.SeatRepository;
import com.movieticket.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class SeatLockService {
    private static final long LOCK_MINUTES = 5;

    private final MovieShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final SeatLockRepository lockRepository;
    private final UserAccountRepository userRepository;
    private final CurrentUserService currentUserService;

    public SeatLockService(
            MovieShowRepository showRepository,
            SeatRepository seatRepository,
            BookingSeatRepository bookingSeatRepository,
            SeatLockRepository lockRepository,
            UserAccountRepository userRepository,
            CurrentUserService currentUserService) {
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.lockRepository = lockRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    public List<ShowSeatDTO> showSeats(UUID showId) {
        MovieShow show = findShow(showId);
        Instant now = Instant.now();
        Map<UUID, SeatAvailability> availability = new HashMap<>();
        Map<UUID, UUID> lockOwners = new HashMap<>();
        for (BookingSeat bookingSeat : bookingSeatRepository.findAllByShowIdWithBooking(showId)) {
            if (bookingSeat.getAllocationStatus() == SeatAllocationStatus.CONFIRMED) {
                availability.put(bookingSeat.getSeat().getId(), SeatAvailability.BOOKED);
            } else if (bookingSeat.getAllocationStatus() == SeatAllocationStatus.HELD
                    && bookingSeat.getBooking().getStatus() == BookingStatus.PENDING_PAYMENT
                    && bookingSeat.getBooking().getPaymentDeadline() != null
                    && bookingSeat.getBooking().getPaymentDeadline().isAfter(now)) {
                availability.put(bookingSeat.getSeat().getId(), SeatAvailability.LOCKED);
            }
        }
        for (SeatLock lock : lockRepository.findActiveByShowId(showId, now)) {
            if (!availability.containsKey(lock.getSeat().getId())) {
                availability.put(lock.getSeat().getId(), SeatAvailability.LOCKED);
            }
            lockOwners.put(lock.getSeat().getId(), lock.getUser().getId());
        }

        return seatRepository.findByScreenIdAndActiveTrueOrderByRowLabelAscSeatNumberAsc(show.getScreen().getId())
                .stream()
                .map(seat -> new ShowSeatDTO(
                        seat.getId(),
                        seat.getRowLabel(),
                        seat.getSeatNumber(),
                        seat.getCategory(),
                        price(show, seat.getCategory()),
                        availability.getOrDefault(seat.getId(), SeatAvailability.AVAILABLE),
                        currentUserService.isCurrentUser(lockOwners.get(seat.getId()))))
                .toList();
    }

    @Transactional
    public SeatLockResponseDTO lockSeats(SeatLockRequestDTO request) {
        UUID userId = currentUserService.requireUserId();
        MovieShow show = findShow(request.showId());
        Instant now = Instant.now();
        if (show.getStatus() != ShowStatus.SCHEDULED || !show.getStartsAt().isAfter(now)) {
            throw new ResourceConflictException("Seats can only be locked for a future scheduled show");
        }
        if (new HashSet<>(request.seatIds()).size() != request.seatIds().size()) {
            throw new ResourceConflictException("Seat list contains duplicates");
        }
        List<Seat> seats = seatRepository.findAllById(request.seatIds());
        if (seats.size() != request.seatIds().size()
                || seats.stream().anyMatch(seat ->
                    !seat.isActive() || !seat.getScreen().getId().equals(show.getScreen().getId()))) {
            throw new ResourceNotFoundException("One or more seats are not available for this show");
        }
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UUID lockGroupId = UUID.randomUUID();
        Instant expiresAt = now.plusSeconds(LOCK_MINUTES * 60);
        for (Seat seat : seats) {
            int inserted = lockRepository.acquireIfAvailable(
                    UUID.randomUUID(), show.getId(), seat.getId(), userId, lockGroupId, expiresAt);
            if (inserted != 1) {
                throw new ResourceConflictException("One or more seats have already been locked or booked");
            }
        }
        return new SeatLockResponseDTO(
                lockGroupId, show.getId(), seats.stream().map(Seat::getId).toList(), expiresAt);
    }

    public SeatLockResponseDTO getLock(UUID lockGroupId) {
        UUID userId = currentUserService.requireUserId();
        List<SeatLock> locks = lockRepository.findByLockGroupIdAndUserIdAndExpiresAtAfter(
                lockGroupId, userId, Instant.now());
        if (locks.isEmpty()) {
            throw new ResourceNotFoundException("Active seat lock not found");
        }
        return new SeatLockResponseDTO(
                lockGroupId,
                locks.get(0).getShow().getId(),
                locks.stream().map(lock -> lock.getSeat().getId()).toList(),
                locks.stream().map(SeatLock::getExpiresAt).min(Instant::compareTo).orElseThrow());
    }

    @Transactional
    public void releaseLock(UUID lockGroupId) {
        int deleted = lockRepository.deleteByLockGroupIdAndUserId(
                lockGroupId, currentUserService.requireUserId());
        if (deleted == 0) {
            throw new ResourceNotFoundException("Active seat lock not found");
        }
    }

    @Transactional
    public int removeExpiredLocks() {
        return lockRepository.deleteByExpiresAtBefore(Instant.now());
    }

    private MovieShow findShow(UUID showId) {
        return showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));
    }

    private java.math.BigDecimal price(MovieShow show, SeatCategory category) {
        return switch (category) {
            case REGULAR -> show.getBasePrice();
            case PREMIUM -> show.getPremiumPrice();
            case RECLINER -> show.getReclinerPrice();
        };
    }
}
