package com.movieticket.service;

import com.movieticket.exception.UnauthorizedUserException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CurrentUserService {
    public UUID requireUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedUserException("Authentication is required");
        }
        String identity = authentication.getName();
        if (identity == null || identity.isBlank()) {
            throw new UnauthorizedUserException("Authenticated user identity is invalid");
        }
        try {
            return UUID.fromString(identity);
        } catch (IllegalArgumentException exception) {
            throw new UnauthorizedUserException("Authenticated user identity is invalid");
        }
    }

    public boolean isCurrentUser(UUID userId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return userId != null
                && authentication != null
                && authentication.isAuthenticated()
                && userId.toString().equals(authentication.getName());
    }
}
