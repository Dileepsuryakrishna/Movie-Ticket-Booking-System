package com.movieticket.repository;

import com.movieticket.model.Theatre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TheatreRepository extends JpaRepository<Theatre, UUID> {
    List<Theatre> findByCityIgnoreCaseAndActiveTrue(String city);
}
