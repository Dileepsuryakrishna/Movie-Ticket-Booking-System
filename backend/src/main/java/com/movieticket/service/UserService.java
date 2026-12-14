package com.movieticket.service;

import com.movieticket.dto.UpdateUserRequestDTO;
import com.movieticket.dto.UserBookingSummaryDTO;
import com.movieticket.dto.UserResponseDTO;
import com.movieticket.dto.UserStatusRequestDTO;
import com.movieticket.exception.DuplicateEmailException;
import com.movieticket.exception.UserNotFoundException;
import com.movieticket.model.UserAccount;
import com.movieticket.model.enums.UserStatus;
import com.movieticket.repository.BookingRepository;
import com.movieticket.repository.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserAccountRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CurrentUserService currentUserService;

    public UserService(
            UserAccountRepository userRepository,
            BookingRepository bookingRepository,
            CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.currentUserService = currentUserService;
    }

    public UserResponseDTO getCurrentProfile() {
        return toResponse(findUser(currentUserService.requireUserId()));
    }

    @Transactional
    public UserResponseDTO updateCurrentProfile(UpdateUserRequestDTO request) {
        UserAccount user = findUser(currentUserService.requireUserId());
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, user.getId())) {
            throw new DuplicateEmailException("An account already uses this email address");
        }
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhoneNumber(normalizeOptional(request.phoneNumber()));
        user.setProfileImageUrl(normalizeOptional(request.profileImageUrl()));
        return toResponse(userRepository.save(user));
    }

    public UserResponseDTO getUser(UUID id) {
        return toResponse(findUser(id));
    }

    public Page<UserResponseDTO> getUsers(String search, Pageable pageable) {
        if (search == null || search.isBlank()) {
            return userRepository.findAll(pageable).map(this::toResponse);
        }
        String term = search.trim();
        return userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        term, term, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public UserResponseDTO updateUserStatus(UUID id, UserStatusRequestDTO request) {
        UserAccount user = findUser(id);
        user.setStatus(request.status());
        return toResponse(userRepository.save(user));
    }

    public Page<UserBookingSummaryDTO> getCurrentBookings(Pageable pageable) {
        return bookingRepository.findHistoryByUserId(currentUserService.requireUserId(), pageable);
    }

    private UserAccount findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    private UserResponseDTO toResponse(UserAccount user) {
        return new UserResponseDTO(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getProfileImageUrl(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt());
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
