
package com.Buy.Metal.Service;

import com.Buy.Metal.Dto.LoginRequest;
import com.Buy.Metal.Dto.LoginResponse;
import com.Buy.Metal.Dto.RegisterRequest;
import com.Buy.Metal.Dto.RegisterResponse;
import com.Buy.Metal.Security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public LoginResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username().trim(),
                        request.password()
                )
        );

        return new LoginResponse(
                jwtService.generateToken(authentication.getName()),
                "Bearer",
                jwtService.getExpirationMs()
        );
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String phoneNumber = request.phoneNumber() == null
                ? null
                : request.phoneNumber().trim();
        if (phoneNumber != null && phoneNumber.isEmpty()) {
            phoneNumber = null;
        }

        if (username.length() < 3) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Username must contain at least 3 characters");
        }

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes");
        }

        try {
            jdbcTemplate.update(
                    "INSERT INTO app_users (username, email, phone_number, password, enabled, role) VALUES (?, ?, ?, ?, ?, ?)",
                    username,
                    email,
                    phoneNumber,
                    passwordEncoder.encode(request.password()),
                    true,
                    "ROLE_USER");

        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Username or email is already registered");
        }

        return new RegisterResponse(username);
    }
}
