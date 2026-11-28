package com.swiftdispatch.auth.service;

import com.swiftdispatch.auth.model.AppUser;
import com.swiftdispatch.auth.model.Role;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-that-is-long-enough-for-hs256";

    @Test
    void generatedTokenCarriesUsernameAndRole() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        AppUser user = new AppUser("alice", "hash", "Alice A", "alice@example.com", null, Role.ADMIN);

        var claims = jwt.parse(jwt.generateToken(user));

        assertThat(claims.getSubject()).isEqualTo("alice");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getIssuer()).isEqualTo("swiftdispatch-auth");
        assertThat(claims.getExpiration()).isInTheFuture();
    }

    @Test
    void tokenFromDifferentSecretIsRejected() {
        JwtService issuer = new JwtService("another-secret-key-that-is-also-long-enough-x", 60_000);
        JwtService verifier = new JwtService(SECRET, 60_000);
        String token = issuer.generateToken(new AppUser("bob", "h", "Bob", "b@example.com", null, Role.CUSTOMER));

        assertThatThrownBy(() -> verifier.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, -1_000);
        String token = jwt.generateToken(new AppUser("carol", "h", "Carol", "c@example.com", null, Role.CUSTOMER));

        assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(JwtException.class);
    }
}
