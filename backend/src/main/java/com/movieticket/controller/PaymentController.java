package com.movieticket.controller;

import com.movieticket.dto.PaymentInitiateRequestDTO;
import com.movieticket.dto.PaymentResponseDTO;
import com.movieticket.dto.PaymentVerifyRequestDTO;
import com.movieticket.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/initiate")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponseDTO initiate(@Valid @RequestBody PaymentInitiateRequestDTO request) {
        return paymentService.initiate(request.bookingId());
    }

    @PostMapping("/verify")
    public PaymentResponseDTO verify(@Valid @RequestBody PaymentVerifyRequestDTO request) {
        return paymentService.verify(request.paymentId());
    }

    @GetMapping("/{id}")
    public PaymentResponseDTO get(@PathVariable UUID id) {
        return paymentService.get(id);
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponseDTO refund(@PathVariable UUID id) {
        return paymentService.refund(id);
    }
}
