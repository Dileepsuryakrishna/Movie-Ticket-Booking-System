package com.movieticket.repository;

import com.movieticket.model.Movie;
import com.movieticket.model.enums.MovieStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovieRepository extends JpaRepository<Movie, UUID> {
    @EntityGraph(attributePaths = "genres")
    @Query("select distinct m from Movie m where m.status = :status")
    List<Movie> findWithGenresByStatus(@Param("status") MovieStatus status);

    @EntityGraph(attributePaths = "genres")
    Optional<Movie> findWithGenresById(UUID id);
}
