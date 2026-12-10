package com.Buy.Metal.Security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTests {

    private static final String SECRET = "a-32-byte-test-secret-for-jwt-signing";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesProtectedRequestWithValidBearerToken() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        UserDetailsService userDetailsService = mock(UserDetailsService.class);
        var user = User.withUsername("alice")
                .password("unused")
                .authorities("ROLE_USER")
                .build();
        when(userDetailsService.loadUserByUsername("alice")).thenReturn(user);

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                jwtService,
                userDetailsService,
                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/metals");
        request.setServletPath("/api/metals");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateToken("alice"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainContinued = new AtomicBoolean();
        FilterChain chain = (servletRequest, servletResponse) -> chainContinued.set(true);

        filter.doFilter(request, response, chain);

        assertTrue(chainContinued.get());
        assertEquals("alice", SecurityContextHolder.getContext().getAuthentication().getName());
        verify(userDetailsService).loadUserByUsername("alice");
    }
}
