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
    @Query("select distinct m from Movie m order by m.title")
    List<Movie> findAllWithGenres();

    @EntityGraph(attributePaths = "genres")
    @Query("select distinct m from Movie m where m.status = :status")
    List<Movie> findWithGenresByStatus(@Param("status") MovieStatus status);

    @EntityGraph(attributePaths = "genres")
    Optional<Movie> findWithGenresById(UUID id);

    @EntityGraph(attributePaths = "genres")
    @Query("""
            select distinct m from Movie m
            where m.status = com.movieticket.model.enums.MovieStatus.PUBLISHED
              and (:query is null or lower(m.title) like lower(concat('%', :query, '%')))
              and (:language is null or lower(m.language) = lower(:language))
              and (:genre is null or exists (
                  select g.id from Movie candidate join candidate.genres g
                  where candidate = m and lower(g.name) = lower(:genre)
              ))
              and (
                  :availability is null
                  or (:availability = 'now-showing' and exists (
                      select s.id from MovieShow s
                      where s.movie = m and s.status = com.movieticket.model.enums.ShowStatus.SCHEDULED
                        and s.startsAt >= :now
                  ))
                  or (:availability = 'upcoming' and (
                      m.releaseDate > :today
                      or not exists (
                          select s.id from MovieShow s
                          where s.movie = m and s.status = com.movieticket.model.enums.ShowStatus.SCHEDULED
                            and s.startsAt >= :now
                      )
                  ))
              )
            """)
    List<Movie> searchPublished(
            @Param("query") String query,
            @Param("genre") String genre,
            @Param("language") String language,
            @Param("availability") String availability,
            @Param("today") java.time.LocalDate today,
            @Param("now") java.time.Instant now);

    @EntityGraph(attributePaths = "genres")
    @Query("""
            select distinct m from Movie m
            where m.status = com.movieticket.model.enums.MovieStatus.PUBLISHED
              and exists (
                  select s.id from MovieShow s
                  where s.movie = m and s.status = com.movieticket.model.enums.ShowStatus.SCHEDULED
                    and s.startsAt >= :now
              )
            order by m.releaseDate desc
            """)
    List<Movie> findNowShowing(@Param("now") java.time.Instant now);

    @EntityGraph(attributePaths = "genres")
    @Query("""
            select distinct m from Movie m
            where m.status = com.movieticket.model.enums.MovieStatus.PUBLISHED
              and (
                  m.releaseDate > :today
                  or not exists (
                      select s.id from MovieShow s
                      where s.movie = m and s.status = com.movieticket.model.enums.ShowStatus.SCHEDULED
                        and s.startsAt >= :now
                  )
              )
            order by m.releaseDate asc
            """)
    List<Movie> findUpcoming(
            @Param("today") java.time.LocalDate today,
            @Param("now") java.time.Instant now);
}
