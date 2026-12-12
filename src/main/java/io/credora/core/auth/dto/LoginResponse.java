package io.credora.core.auth.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {}
