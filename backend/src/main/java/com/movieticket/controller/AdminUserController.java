package com.movieticket.controller;

import com.movieticket.dto.UserResponseDTO;
import com.movieticket.dto.UserStatusRequestDTO;
import com.movieticket.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public Page<UserResponseDTO> getUsers(
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return userService.getUsers(search, pageable);
    }

    @PatchMapping("/{id}/status")
    public UserResponseDTO updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UserStatusRequestDTO request) {
        return userService.updateUserStatus(id, request);
    }
}
