package com.movieticket.controller;

import com.movieticket.dto.ScreenRequestDTO;
import com.movieticket.dto.ScreenResponseDTO;
import com.movieticket.dto.SeatRequestDTO;
import com.movieticket.dto.SeatResponseDTO;
import com.movieticket.dto.TheatreRequestDTO;
import com.movieticket.dto.TheatreResponseDTO;
import com.movieticket.service.VenueService;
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
public class VenueController {
    private final VenueService venueService;

    public VenueController(VenueService venueService) {
        this.venueService = venueService;
    }

    @GetMapping("/theatres")
    public List<TheatreResponseDTO> theatres(@RequestParam(required = false) String city) {
        return venueService.theatres(city);
    }

    @GetMapping("/theatres/city/{city}")
    public List<TheatreResponseDTO> theatresByCity(@PathVariable String city) {
        return venueService.theatres(city);
    }

    @GetMapping("/theatres/{id}")
    public TheatreResponseDTO theatre(@PathVariable UUID id) {
        return venueService.theatre(id);
    }

    @PostMapping("/theatres")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TheatreResponseDTO createTheatre(@Valid @RequestBody TheatreRequestDTO request) {
        return venueService.createTheatre(request);
    }

    @PutMapping("/theatres/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TheatreResponseDTO updateTheatre(
            @PathVariable UUID id, @Valid @RequestBody TheatreRequestDTO request) {
        return venueService.updateTheatre(id, request);
    }

    @DeleteMapping("/theatres/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteTheatre(@PathVariable UUID id) {
        venueService.deleteTheatre(id);
    }

    @GetMapping("/theatres/{theatreId}/screens")
    public List<ScreenResponseDTO> screens(@PathVariable UUID theatreId) {
        return venueService.screens(theatreId);
    }

    @PostMapping("/theatres/{theatreId}/screens")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ScreenResponseDTO createScreen(
            @PathVariable UUID theatreId, @Valid @RequestBody ScreenRequestDTO request) {
        return venueService.createScreen(theatreId, request);
    }

    @PutMapping("/screens/{screenId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ScreenResponseDTO updateScreen(
            @PathVariable UUID screenId, @Valid @RequestBody ScreenRequestDTO request) {
        return venueService.updateScreen(screenId, request);
    }

    @DeleteMapping("/screens/{screenId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteScreen(@PathVariable UUID screenId) {
        venueService.deleteScreen(screenId);
    }

    @GetMapping("/screens/{screenId}/seats")
    public List<SeatResponseDTO> seats(@PathVariable UUID screenId) {
        return venueService.seats(screenId);
    }

    @PostMapping("/screens/{screenId}/seats")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public SeatResponseDTO createSeat(
            @PathVariable UUID screenId, @Valid @RequestBody SeatRequestDTO request) {
        return venueService.createSeat(screenId, request);
    }

    @PutMapping("/seats/{seatId}")
    @PreAuthorize("hasRole('ADMIN')")
    public SeatResponseDTO updateSeat(
            @PathVariable UUID seatId, @Valid @RequestBody SeatRequestDTO request) {
        return venueService.updateSeat(seatId, request);
    }

    @DeleteMapping("/seats/{seatId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteSeat(@PathVariable UUID seatId) {
        venueService.deleteSeat(seatId);
    }
}
