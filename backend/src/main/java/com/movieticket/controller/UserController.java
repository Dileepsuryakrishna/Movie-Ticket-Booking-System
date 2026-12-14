package com.movieticket.controller;

import com.movieticket.dto.UpdateUserRequestDTO;
import com.movieticket.dto.UserBookingSummaryDTO;
import com.movieticket.dto.UserResponseDTO;
import com.movieticket.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponseDTO me() {
        return userService.getCurrentProfile();
    }

    @PutMapping("/me")
    public UserResponseDTO updateMe(@Valid @RequestBody UpdateUserRequestDTO request) {
        return userService.updateCurrentProfile(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponseDTO getUser(@PathVariable UUID id) {
        return userService.getUser(id);
    }

    @GetMapping("/me/bookings")
    public Page<UserBookingSummaryDTO> myBookings(Pageable pageable) {
        return userService.getCurrentBookings(pageable);
    }
}
