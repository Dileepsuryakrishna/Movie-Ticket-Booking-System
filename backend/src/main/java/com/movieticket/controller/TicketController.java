package com.movieticket.controller;

import com.movieticket.dto.TicketResponseDTO;
import com.movieticket.dto.TicketValidationRequestDTO;
import com.movieticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/{id}")
    public TicketResponseDTO get(@PathVariable UUID id) {
        return ticketService.get(id);
    }

    @GetMapping("/{bookingId}/qr")
    public ResponseEntity<byte[]> qr(@PathVariable UUID bookingId) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(ticketService.qrPng(bookingId));
    }

    @GetMapping("/{bookingId}/download")
    public ResponseEntity<byte[]> download(@PathVariable UUID bookingId) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"movie-ticket.pdf\"")
                .body(ticketService.pdf(bookingId));
    }

    @PostMapping("/validate")
    @PreAuthorize("hasRole('ADMIN')")
    public TicketResponseDTO validate(@Valid @RequestBody TicketValidationRequestDTO request) {
        return ticketService.validate(request.ticketCode());
    }
}
