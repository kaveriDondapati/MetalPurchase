package com.Buy.Metal.Security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTests {

    private static final String SECRET = "a-32-byte-test-secret-for-jwt-signing";

    @Test
    void generatesTokensForTheExpectedUser() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.generateToken("alice");
        var user = User.withUsername("alice").password("unused").authorities("ROLE_USER").build();

        assertEquals("alice", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, user));
        assertFalse(jwtService.isTokenValid(
                token,
                User.withUsername("bob").password("unused").authorities("ROLE_USER").build()));
    }

    @Test
    void rejectsTokensSignedWithAnotherSecret() {
        JwtService signer = new JwtService(SECRET, 60_000);
        JwtService verifier = new JwtService("a-different-32-byte-secret-for-signing", 60_000);

        assertThrows(JwtException.class, () -> verifier.extractUsername(signer.generateToken("alice")));
    }
}
