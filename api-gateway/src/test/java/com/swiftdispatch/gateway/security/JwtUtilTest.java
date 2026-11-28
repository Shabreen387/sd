package com.swiftdispatch.gateway.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    static final String SECRET = "test-secret-key-that-is-long-enough-for-hs256-signing";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET);

    @Test
    void validTokenReturnsClaims() {
        String token = TestTokens.create(SECRET, "alice", "CUSTOMER", 60_000);
        var claims = jwtUtil.validate(token);
        assertThat(claims.getSubject()).isEqualTo("alice");
        assertThat(claims.get("role", String.class)).isEqualTo("CUSTOMER");
    }

    @Test
    void expiredTokenIsRejected() {
        String token = TestTokens.create(SECRET, "alice", "CUSTOMER", -1_000);
        assertThatThrownBy(() -> jwtUtil.validate(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithOtherKeyIsRejected() {
        String token = TestTokens.create("a-completely-different-secret-key-of-enough-length", "mallory", "ADMIN", 60_000);
        assertThatThrownBy(() -> jwtUtil.validate(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void openPathsAreRecognised() {
        assertThat(JwtAuthenticationFilter.isOpen("/auth/login")).isTrue();
        assertThat(JwtAuthenticationFilter.isOpen("/actuator/health")).isTrue();
        assertThat(JwtAuthenticationFilter.isOpen("/api/shipments")).isFalse();
    }
}
