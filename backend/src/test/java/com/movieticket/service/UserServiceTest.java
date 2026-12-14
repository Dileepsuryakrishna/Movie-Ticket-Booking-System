package com.movieticket.service;

import com.movieticket.dto.UpdateUserRequestDTO;
import com.movieticket.exception.DuplicateEmailException;
import com.movieticket.model.UserAccount;
import com.movieticket.model.enums.UserRole;
import com.movieticket.model.enums.UserStatus;
import com.movieticket.repository.BookingRepository;
import com.movieticket.repository.UserAccountRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    private static final UUID CURRENT_USER_ID = UUID.randomUUID();

    @Mock
    private UserAccountRepository userRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void clearSecurityContext() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void updatesOnlyProfileFieldsForCurrentUser() throws Exception {
        UserAccount user = account();
        when(currentUserService.requireUserId()).thenReturn(CURRENT_USER_ID);
        when(userRepository.findById(CURRENT_USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("new@example.com", CURRENT_USER_ID)).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);

        var result = userService.updateCurrentProfile(
                new UpdateUserRequestDTO("New Name", "New@Example.com", "+1 555 0100", "https://example.com/p.png"));

        assertEquals("New Name", result.fullName());
        assertEquals("new@example.com", result.email());
        assertEquals("https://example.com/p.png", result.profileImageUrl());
        assertEquals("stored-hash", user.getPasswordHash());
        assertEquals(UserRole.ADMIN, user.getRole());
        assertEquals(UserStatus.DISABLED, user.getStatus());
        verify(userRepository).save(user);
    }

    @Test
    void rejectsEmailAlreadyOwnedByAnotherAccount() throws Exception {
        when(currentUserService.requireUserId()).thenReturn(CURRENT_USER_ID);
        when(userRepository.findById(CURRENT_USER_ID)).thenReturn(Optional.of(account()));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("taken@example.com", CURRENT_USER_ID)).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.updateCurrentProfile(
                new UpdateUserRequestDTO("Name", "taken@example.com", null, null)));
        verify(userRepository, never()).save(any());
    }

    private UserAccount account() throws Exception {
        UserAccount user = new UserAccount();
        setField(user, "id", CURRENT_USER_ID);
        setField(user, "createdAt", Instant.parse("2026-01-01T00:00:00Z"));
        setField(user, "updatedAt", Instant.parse("2026-01-01T00:00:00Z"));
        user.setFullName("Old Name");
        user.setEmail("old@example.com");
        user.setPasswordHash("stored-hash");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserStatus.DISABLED);
        return user;
    }

    private void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getSuperclass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
