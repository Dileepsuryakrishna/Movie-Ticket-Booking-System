package com.movieticket.repository;

import com.movieticket.model.SeatLock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SeatLockRepository extends JpaRepository<SeatLock, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO seat_lock
                (id, show_id, seat_id, user_id, lock_group_id, expires_at, created_at, updated_at)
            SELECT
                :id, :showId, :seatId, :userId, :lockGroupId, :expiresAt,
                CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            WHERE NOT EXISTS (
                SELECT 1 FROM booking_seat
                WHERE show_id = :showId
                  AND seat_id = :seatId
                  AND allocation_status IN ('HELD', 'CONFIRMED')
            )
            ON CONFLICT (show_id, seat_id) DO UPDATE
                SET id = EXCLUDED.id,
                    user_id = EXCLUDED.user_id,
                    lock_group_id = EXCLUDED.lock_group_id,
                    expires_at = EXCLUDED.expires_at,
                    updated_at = CURRENT_TIMESTAMP
                WHERE seat_lock.expires_at <= CURRENT_TIMESTAMP
                  AND NOT EXISTS (
                      SELECT 1 FROM booking_seat
                      WHERE show_id = :showId
                        AND seat_id = :seatId
                        AND allocation_status IN ('HELD', 'CONFIRMED')
                  )
            """, nativeQuery = true)
    int acquireIfAvailable(
            @Param("id") UUID id,
            @Param("showId") UUID showId,
            @Param("seatId") UUID seatId,
            @Param("userId") UUID userId,
            @Param("lockGroupId") UUID lockGroupId,
            @Param("expiresAt") Instant expiresAt);

    List<SeatLock> findByLockGroupIdAndUserIdAndExpiresAtAfter(
            UUID lockGroupId, UUID userId, Instant now);

    @Query("""
            select lock from SeatLock lock
            join fetch lock.seat
            where lock.show.id = :showId and lock.expiresAt > :now
            """)
    List<SeatLock> findActiveByShowId(@Param("showId") UUID showId, @Param("now") Instant now);
    List<SeatLock> findByLockGroupIdAndUserId(UUID lockGroupId, UUID userId);

    int deleteByLockGroupIdAndUserId(UUID lockGroupId, UUID userId);
    int deleteByExpiresAtBefore(Instant now);
}
