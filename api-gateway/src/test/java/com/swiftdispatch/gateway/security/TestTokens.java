package com.swiftdispatch.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.util.Date;

final class TestTokens {
    private TestTokens() {
    }

    static String create(String secret, String user, String role, long ttlMillis) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(user)
                .claim("role", role)
                .issuedAt(new Date(now - 5_000))
                .expiration(new Date(now + ttlMillis))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
