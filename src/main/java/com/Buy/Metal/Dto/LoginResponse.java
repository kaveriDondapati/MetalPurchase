package com.Buy.Metal.Dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInMs) {
}
