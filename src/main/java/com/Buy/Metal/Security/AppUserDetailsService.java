
package com.Buy.Metal.Security;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AppUserDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbcTemplate;

    public AppUserDetailsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        try {
            return findUser(
                    "SELECT username, password, enabled, role FROM app_users WHERE username = ?",
                    username
            );
        } catch (EmptyResultDataAccessException exception) {
            try {
                return findUser(
                        "SELECT username, password, enabled, role FROM app_users WHERE LOWER(email) = LOWER(?)",
                        username);
            } catch (EmptyResultDataAccessException emailException) {
                throw new UsernameNotFoundException("User not found", emailException);
            }
        }
    }

    private UserDetails findUser(String query, String identifier) {
        return jdbcTemplate.queryForObject(
                query,
                (rs, rowNum) -> User.withUsername(rs.getString("username"))
                        .password(rs.getString("password"))
                        .authorities(rs.getString("role"))
                        .disabled(!rs.getBoolean("enabled"))
                        .build(),
                identifier);
    }
}
