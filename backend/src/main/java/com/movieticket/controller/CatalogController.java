package com.movieticket.controller;

import com.movieticket.dto.GenreRequestDTO;
import com.movieticket.dto.GenreResponseDTO;
import com.movieticket.dto.MovieRequestDTO;
import com.movieticket.dto.MovieResponseDTO;
import com.movieticket.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/movies")
    public List<MovieResponseDTO> movies(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String availability) {
        return catalogService.movies(q, genre, language, availability);
    }

    @GetMapping("/movies/search")
    public List<MovieResponseDTO> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String language) {
        return catalogService.movies(q, genre, language, null);
    }

    @GetMapping("/movies/now-showing")
    public List<MovieResponseDTO> nowShowing() {
        return catalogService.nowShowing();
    }

    @GetMapping("/movies/upcoming")
    public List<MovieResponseDTO> upcoming() {
        return catalogService.upcoming();
    }

    @GetMapping("/movies/{id}")
    public MovieResponseDTO movie(@PathVariable UUID id) {
        return catalogService.movie(id);
    }

    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public MovieResponseDTO createMovie(@Valid @RequestBody MovieRequestDTO request) {
        return catalogService.createMovie(request);
    }

    @PutMapping("/movies/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MovieResponseDTO updateMovie(@PathVariable UUID id, @Valid @RequestBody MovieRequestDTO request) {
        return catalogService.updateMovie(id, request);
    }

    @DeleteMapping("/movies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteMovie(@PathVariable UUID id) {
        catalogService.deleteMovie(id);
    }

    @GetMapping("/genres")
    public List<GenreResponseDTO> genres() {
        return catalogService.genres();
    }

    @PostMapping("/genres")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public GenreResponseDTO createGenre(@Valid @RequestBody GenreRequestDTO request) {
        return catalogService.createGenre(request);
    }

    @PutMapping("/genres/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public GenreResponseDTO updateGenre(@PathVariable UUID id, @Valid @RequestBody GenreRequestDTO request) {
        return catalogService.updateGenre(id, request);
    }

    @DeleteMapping("/genres/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteGenre(@PathVariable UUID id) {
        catalogService.deleteGenre(id);
    }
}
