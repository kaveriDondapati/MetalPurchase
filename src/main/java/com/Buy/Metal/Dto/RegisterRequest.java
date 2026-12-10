package com.Buy.Metal.Dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 50)
        String username,

        @NotBlank
        @Email
        String email,

        @Size(max = 30)
        String phoneNumber,

        @NotBlank
        @Size(min = 8)
        String password
) {
}