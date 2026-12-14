package com.movieticket.repository;

import com.movieticket.model.MovieShow;
import com.movieticket.model.enums.ShowStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MovieShowRepository extends JpaRepository<MovieShow, UUID> {
    List<MovieShow> findByMovieIdAndStatusAndStartsAtBetweenOrderByStartsAt(
            UUID movieId, ShowStatus status, Instant from, Instant to);

    List<MovieShow> findByScreenTheatreIdAndStatusAndStartsAtBetweenOrderByStartsAt(
            UUID theatreId, ShowStatus status, Instant from, Instant to);
}
