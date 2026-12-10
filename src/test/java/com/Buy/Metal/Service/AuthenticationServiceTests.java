package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.RegisterRequest;
import com.Buy.Metal.Security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthenticationServiceTests {

    private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final AuthenticationService authenticationService =
            new AuthenticationService(authenticationManager, jwtService, jdbcTemplate, passwordEncoder);

    @Test
    void registersUserWithEncodedPassword() {
        when(passwordEncoder.encode("strong-password")).thenReturn("bcrypt-hash");

        var response = authenticationService.register(
                new RegisterRequest(
                        "  alice  ", " ALICE@EXAMPLE.COM ", "555-0100", "strong-password"));

        assertEquals("alice", response.username());
        verify(jdbcTemplate).update(
                eq("INSERT INTO app_users (username, email, phone_number, password, enabled, role) VALUES (?, ?, ?, ?, ?, ?)"),
                eq("alice"),
                eq("alice@example.com"),
                eq("555-0100"),
                eq("bcrypt-hash"),
                eq(true),
                eq("ROLE_USER"));
    }

    @Test
    void rejectsDuplicateUsernames() {
        when(passwordEncoder.encode("strong-password")).thenReturn("bcrypt-hash");
        when(jdbcTemplate.update(
                eq("INSERT INTO app_users (username, email, phone_number, password, enabled, role) VALUES (?, ?, ?, ?, ?, ?)"),
                eq("alice"),
                eq("alice@example.com"),
                isNull(),
                eq("bcrypt-hash"),
                eq(true),
                eq("ROLE_USER")))
                .thenThrow(new DuplicateKeyException("duplicate"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authenticationService.register(
                        new RegisterRequest(
                                "alice", "alice@example.com", null, "strong-password")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }
}
