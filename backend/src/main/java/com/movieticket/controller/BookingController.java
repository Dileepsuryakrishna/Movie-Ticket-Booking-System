package com.movieticket.controller;

import com.movieticket.dto.BookingCreateRequestDTO;
import com.movieticket.dto.BookingResponseDTO;
import com.movieticket.dto.UserBookingSummaryDTO;
import com.movieticket.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponseDTO create(@Valid @RequestBody BookingCreateRequestDTO request) {
        return bookingService.create(request);
    }

    @GetMapping("/my-bookings")
    public Page<UserBookingSummaryDTO> myBookings(Pageable pageable) {
        return bookingService.myBookings(pageable);
    }

    @GetMapping("/{id}")
    public BookingResponseDTO get(@PathVariable UUID id) {
        return bookingService.get(id);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponseDTO cancel(@PathVariable UUID id) {
        return bookingService.cancel(id);
    }
}
