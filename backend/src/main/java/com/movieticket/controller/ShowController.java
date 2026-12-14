package com.movieticket.controller;

import com.movieticket.dto.ShowRequestDTO;
import com.movieticket.dto.ShowResponseDTO;
import com.movieticket.service.ShowService;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ShowController {
    private final ShowService showService;

    public ShowController(ShowService showService) {
        this.showService = showService;
    }

    @GetMapping("/shows")
    public List<ShowResponseDTO> shows(
            @RequestParam(required = false) UUID movieId,
            @RequestParam(required = false) UUID theatreId,
            @RequestParam(required = false) LocalDate date) {
        return showService.shows(movieId, theatreId, date);
    }

    @GetMapping("/shows/{id}")
    public ShowResponseDTO show(@PathVariable UUID id) {
        return showService.show(id);
    }

    @GetMapping("/movies/{movieId}/shows")
    public List<ShowResponseDTO> movieShows(
            @PathVariable UUID movieId,
            @RequestParam(required = false) LocalDate date) {
        return showService.shows(movieId, null, date);
    }

    @GetMapping("/theatres/{theatreId}/shows")
    public List<ShowResponseDTO> theatreShows(
            @PathVariable UUID theatreId,
            @RequestParam(required = false) LocalDate date) {
        return showService.shows(null, theatreId, date);
    }

    @PostMapping("/shows")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ShowResponseDTO create(@Valid @RequestBody ShowRequestDTO request) {
        return showService.create(request);
    }

    @PutMapping("/shows/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ShowResponseDTO update(@PathVariable UUID id, @Valid @RequestBody ShowRequestDTO request) {
        return showService.update(id, request);
    }

    @DeleteMapping("/shows/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable UUID id) {
        showService.delete(id);
    }
}
