package com.movieticket.repository;

import com.movieticket.model.MovieShow;
import com.movieticket.model.enums.ShowStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MovieShowRepository extends JpaRepository<MovieShow, UUID> {
    List<MovieShow> findByMovieIdAndStatusAndStartsAtBetweenOrderByStartsAt(
            UUID movieId, ShowStatus status, Instant from, Instant to);

    List<MovieShow> findByScreenTheatreIdAndStatusAndStartsAtBetweenOrderByStartsAt(
            UUID theatreId, ShowStatus status, Instant from, Instant to);

    @Query("""
            select (count(s) > 0) from MovieShow s
            where s.screen.id = :screenId
              and s.status <> com.movieticket.model.enums.ShowStatus.CANCELLED
              and s.startsAt < :endsAt and s.endsAt > :startsAt
              and (:excludeId is null or s.id <> :excludeId)
            """)
    boolean existsOverlappingShow(
            @Param("screenId") UUID screenId,
            @Param("startsAt") Instant startsAt,
            @Param("endsAt") Instant endsAt,
            @Param("excludeId") UUID excludeId);

    @Query("""
            select s from MovieShow s
            join fetch s.movie
            join fetch s.screen screen
            join fetch screen.theatre
            where (:movieId is null or s.movie.id = :movieId)
              and (:theatreId is null or screen.theatre.id = :theatreId)
              and (:fromTime is null or s.startsAt >= :fromTime)
              and (:toTime is null or s.startsAt < :toTime)
              and s.status = com.movieticket.model.enums.ShowStatus.SCHEDULED
            order by s.startsAt
            """)
    List<MovieShow> searchScheduledShows(
            @Param("movieId") UUID movieId,
            @Param("theatreId") UUID theatreId,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime);
}
