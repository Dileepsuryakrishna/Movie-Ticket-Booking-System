package com.movieticket.service;

import com.movieticket.dto.GenreRequestDTO;
import com.movieticket.dto.GenreResponseDTO;
import com.movieticket.dto.MovieRequestDTO;
import com.movieticket.dto.MovieResponseDTO;
import com.movieticket.exception.ResourceConflictException;
import com.movieticket.exception.ResourceNotFoundException;
import com.movieticket.model.Genre;
import com.movieticket.model.Movie;
import com.movieticket.model.enums.MovieStatus;
import com.movieticket.repository.GenreRepository;
import com.movieticket.repository.MovieRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final MovieRepository movieRepository;
    private final GenreRepository genreRepository;

    public CatalogService(MovieRepository movieRepository, GenreRepository genreRepository) {
        this.movieRepository = movieRepository;
        this.genreRepository = genreRepository;
    }

    public List<MovieResponseDTO> movies(String query, String genre, String language, String availability) {
        List<Movie> movies;
        String normalizedAvailability = normalize(availability);
        if (query == null && genre == null && language == null && normalizedAvailability == null && isAdmin()) {
            movies = movieRepository.findAllWithGenres();
        } else {
            if (!"now-showing".equals(normalizedAvailability) && !"upcoming".equals(normalizedAvailability)) {
                normalizedAvailability = null;
            }
            Instant now = Instant.now();
            movies = movieRepository.searchPublished(
                    normalize(query),
                    normalize(genre),
                    normalize(language),
                    normalizedAvailability,
                    LocalDate.now(),
                    now);
        }
        return movies.stream().map(this::toMovieResponse).toList();
    }

    public List<MovieResponseDTO> nowShowing() {
        return movieRepository.findNowShowing(LocalDate.now(), Instant.now())
                .stream().map(this::toMovieResponse).toList();
    }

    public List<MovieResponseDTO> upcoming() {
        return movieRepository.findUpcoming(LocalDate.now())
                .stream().map(this::toMovieResponse).toList();
    }

    public MovieResponseDTO movie(UUID id) {
        Movie movie = movieRepository.findWithGenresById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));
        if (movie.getStatus() != MovieStatus.PUBLISHED && !isAdmin()) {
            throw new ResourceNotFoundException("Movie not found");
        }
        return toMovieResponse(movie);
    }

    @Transactional
    public MovieResponseDTO createMovie(MovieRequestDTO request) {
        Movie movie = new Movie();
        applyMovieRequest(movie, request);
        return toMovieResponse(movieRepository.save(movie));
    }

    @Transactional
    public MovieResponseDTO updateMovie(UUID id, MovieRequestDTO request) {
        Movie movie = movieRepository.findWithGenresById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));
        applyMovieRequest(movie, request);
        return toMovieResponse(movieRepository.save(movie));
    }

    @Transactional
    public void deleteMovie(UUID id) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));
        movieRepository.delete(movie);
    }

    public List<GenreResponseDTO> genres() {
        return genreRepository.findAllByOrderByNameAsc().stream().map(this::toGenreResponse).toList();
    }

    @Transactional
    public GenreResponseDTO createGenre(GenreRequestDTO request) {
        String name = request.name().trim();
        if (genreRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new ResourceConflictException("Genre already exists");
        }
        Genre genre = new Genre();
        genre.setName(name);
        return toGenreResponse(genreRepository.save(genre));
    }

    @Transactional
    public GenreResponseDTO updateGenre(UUID id, GenreRequestDTO request) {
        Genre genre = genreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Genre not found"));
        String name = request.name().trim();
        genreRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new ResourceConflictException("Genre already exists"); });
        genre.setName(name);
        return toGenreResponse(genreRepository.save(genre));
    }

    @Transactional
    public void deleteGenre(UUID id) {
        Genre genre = genreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Genre not found"));
        genreRepository.delete(genre);
    }

    private void applyMovieRequest(Movie movie, MovieRequestDTO request) {
        movie.setTitle(request.title().trim());
        movie.setDescription(request.description());
        movie.setDurationMinutes(request.durationMinutes());
        movie.setLanguage(request.language().trim());
        movie.setReleaseDate(request.releaseDate());
        movie.setCertification(request.certification());
        movie.setPosterUrl(request.posterUrl());
        movie.setTrailerUrl(request.trailerUrl());
        movie.setStatus(request.status() == null ? MovieStatus.DRAFT : request.status());
        Set<UUID> genreIds = request.genreIds() == null ? Set.of() : request.genreIds();
        List<Genre> genres = genreIds.isEmpty() ? List.of() : genreRepository.findAllById(genreIds);
        if (genres.size() != genreIds.size()) {
            throw new ResourceNotFoundException("One or more genres were not found");
        }
        movie.getGenres().clear();
        movie.getGenres().addAll(new HashSet<>(genres));
    }

    private MovieResponseDTO toMovieResponse(Movie movie) {
        return new MovieResponseDTO(
                movie.getId(), movie.getTitle(), movie.getDescription(), movie.getDurationMinutes(),
                movie.getLanguage(), movie.getReleaseDate(), movie.getCertification(),
                movie.getPosterUrl(), movie.getTrailerUrl(), movie.getStatus(),
                movie.getGenres().stream().map(this::toGenreResponse).toList());
    }

    private GenreResponseDTO toGenreResponse(Genre genre) {
        return new GenreResponseDTO(genre.getId(), genre.getName());
    }

    private boolean isAdmin() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
