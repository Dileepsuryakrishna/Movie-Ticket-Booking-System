package com.movieticket.controller;

import com.movieticket.dto.UserResponseDTO;
import com.movieticket.model.enums.UserRole;
import com.movieticket.model.enums.UserStatus;
import com.movieticket.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user-management-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.jwt.issuer=test"
})
@AutoConfigureMockMvc
class UserControllerSecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void userCannotReadAdminUserList() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(user("customer").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanReadAdminUserList() throws Exception {
        when(userService.getUsers(eq(null), any())).thenReturn(Page.empty());

        mockMvc.perform(get("/api/admin/users").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        verify(userService).getUsers(eq(null), any());
    }

    @Test
    void userCannotReadAnotherUsersById() throws Exception {
        mockMvc.perform(get("/api/users/{id}", UUID.randomUUID()).with(user("customer").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidUserIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/users/not-a-uuid").with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownProfileEndpointDoesNotAcceptAnIdentityFromTheRequest() throws Exception {
        when(userService.getCurrentProfile()).thenReturn(new UserResponseDTO(
                UUID.fromString("d0ebebca-3cad-4ce4-b224-37b4c763db98"),
                "Customer", "customer@example.com", null, null,
                UserRole.CUSTOMER, UserStatus.ACTIVE, Instant.parse("2026-01-01T00:00:00Z")));

        mockMvc.perform(get("/api/users/me")
                        .param("userId", UUID.randomUUID().toString())
                        .with(user("customer").roles("USER"))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(userService).getCurrentProfile();
    }

    @Test
    void profileEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profileUpdateCannotChangeIdPasswordRoleOrStatus() throws Exception {
        when(userService.updateCurrentProfile(any())).thenReturn(new UserResponseDTO(
                UUID.fromString("d0ebebca-3cad-4ce4-b224-37b4c763db98"),
                "Customer", "customer@example.com", null, null,
                UserRole.CUSTOMER, UserStatus.ACTIVE, Instant.parse("2026-01-01T00:00:00Z")));

        mockMvc.perform(put("/api/users/me")
                        .with(user("customer").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Customer",
                                  "email": "customer@example.com",
                                  "id": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                                  "passwordHash": "attacker-value",
                                  "role": "ADMIN",
                                  "status": "DISABLED"
                                }
                                """))
                .andExpect(status().isOk());

        org.mockito.ArgumentCaptor<com.movieticket.dto.UpdateUserRequestDTO> request =
                org.mockito.ArgumentCaptor.forClass(com.movieticket.dto.UpdateUserRequestDTO.class);
        verify(userService).updateCurrentProfile(request.capture());
        org.junit.jupiter.api.Assertions.assertEquals("customer@example.com", request.getValue().email());
    }

    @Test
    void adminCanDeactivateAccount() throws Exception {
        UUID userId = UUID.randomUUID();
        when(userService.updateUserStatus(eq(userId), any())).thenReturn(new UserResponseDTO(
                userId, "Customer", "customer@example.com", null, null,
                UserRole.CUSTOMER, UserStatus.DISABLED, Instant.parse("2026-01-01T00:00:00Z")));

        mockMvc.perform(patch("/api/admin/users/{id}/status", userId)
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk());

        verify(userService).updateUserStatus(eq(userId), any());
    }

    @Test
    void registrationAndLoginIssueBearerTokenWithoutAllowingRoleAssignment() throws Exception {
        String registerBody = """
                {
                  "fullName": "Movie Customer",
                  "email": "customer@example.com",
                  "password": "secure-password-123",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"CUSTOMER@example.com","password":"secure-password-123"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Matcher tokenMatcher = Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(loginResponse);
        org.junit.jupiter.api.Assertions.assertTrue(tokenMatcher.find());
        String token = tokenMatcher.group(1);

        when(userService.getCurrentProfile()).thenReturn(new UserResponseDTO(
                UUID.fromString("d0ebebca-3cad-4ce4-b224-37b4c763db98"),
                "Movie Customer", "customer@example.com", null, null,
                UserRole.CUSTOMER, UserStatus.ACTIVE, Instant.parse("2026-01-01T00:00:00Z")));
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }
}
