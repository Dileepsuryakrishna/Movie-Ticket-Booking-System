package com.movieticket.repository;

import com.movieticket.model.Screen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ScreenRepository extends JpaRepository<Screen, UUID> {
    List<Screen> findByTheatreIdAndActiveTrue(UUID theatreId);
}
