package com.swiftdispatch.auth.dto;

public record AuthResponse(String token, String tokenType, long expiresInSeconds,
                           String username, String fullName, String role) {
}
