package com.movieticket.repository;

import com.movieticket.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByMovieIdOrderByCreatedAtDesc(UUID movieId, Pageable pageable);
}
