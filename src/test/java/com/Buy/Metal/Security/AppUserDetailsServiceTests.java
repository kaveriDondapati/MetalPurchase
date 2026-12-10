package com.Buy.Metal.Security;

import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppUserDetailsServiceTests {

    private static final String BY_USERNAME =
            "SELECT username, password, enabled, role FROM app_users WHERE username = ?";
    private static final String BY_EMAIL =
            "SELECT username, password, enabled, role FROM app_users WHERE LOWER(email) = LOWER(?)";

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final AppUserDetailsService userDetailsService = new AppUserDetailsService(jdbcTemplate);

    @Test
    void loadsAccountByEmailWhenUsernameDoesNotMatch() {
        String email = "alice@example.com";
        UserDetails user = User.withUsername("alice")
                .password("bcrypt-hash")
                .authorities("ROLE_USER")
                .build();

        when(jdbcTemplate.queryForObject(
                eq(BY_USERNAME),
                org.mockito.ArgumentMatchers.<RowMapper<UserDetails>>any(),
                eq(email)))
                .thenThrow(new EmptyResultDataAccessException(1));
        when(jdbcTemplate.queryForObject(
                eq(BY_EMAIL),
                org.mockito.ArgumentMatchers.<RowMapper<UserDetails>>any(),
                eq(email)))
                .thenReturn(user);

        assertEquals("alice", userDetailsService.loadUserByUsername(email).getUsername());
    }

    @Test
    void reportsUnknownAccountWhenNeitherIdentifierMatches() {
        String identifier = "missing@example.com";
        when(jdbcTemplate.queryForObject(
                eq(BY_USERNAME),
                org.mockito.ArgumentMatchers.<RowMapper<UserDetails>>any(),
                eq(identifier)))
                .thenThrow(new EmptyResultDataAccessException(1));
        when(jdbcTemplate.queryForObject(
                eq(BY_EMAIL),
                org.mockito.ArgumentMatchers.<RowMapper<UserDetails>>any(),
                eq(identifier)))
                .thenThrow(new EmptyResultDataAccessException(1));

        assertThrows(
                org.springframework.security.core.userdetails.UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(identifier));
    }
}
