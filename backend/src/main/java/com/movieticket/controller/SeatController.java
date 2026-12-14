package com.movieticket.controller;

import com.movieticket.dto.SeatLockRequestDTO;
import com.movieticket.dto.SeatLockResponseDTO;
import com.movieticket.dto.ShowSeatDTO;
import com.movieticket.service.SeatLockService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class SeatController {
    private final SeatLockService seatLockService;

    public SeatController(SeatLockService seatLockService) {
        this.seatLockService = seatLockService;
    }

    @GetMapping("/shows/{showId}/seats")
    public List<ShowSeatDTO> showSeats(@PathVariable UUID showId) {
        return seatLockService.showSeats(showId);
    }

    @PostMapping("/bookings/lock-seats")
    @ResponseStatus(HttpStatus.CREATED)
    public SeatLockResponseDTO lockSeats(@Valid @RequestBody SeatLockRequestDTO request) {
        return seatLockService.lockSeats(request);
    }

    @GetMapping("/bookings/locks/{lockId}")
    public SeatLockResponseDTO getLock(@PathVariable UUID lockId) {
        return seatLockService.getLock(lockId);
    }

    @DeleteMapping("/bookings/locks/{lockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void releaseLock(@PathVariable UUID lockId) {
        seatLockService.releaseLock(lockId);
    }
}
