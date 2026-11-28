package com.swiftdispatch.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the real gateway (Eureka disabled, so no downstream instances exist) and checks that
 * the JWT filter blocks unauthenticated traffic before any routing happens.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "eureka.client.enabled=false",
        "jwt.secret=" + GatewaySecurityIntegrationTest.SECRET
})
class GatewaySecurityIntegrationTest {

    static final String SECRET = "integration-secret-key-that-is-long-enough-for-hs256";

    @Autowired
    WebTestClient client;

    @Test
    void requestWithoutTokenIsUnauthorized() {
        client.get().uri("/api/shipments").exchange()
                .expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.status").isEqualTo(401);
    }

    @Test
    void requestWithGarbageTokenIsUnauthorized() {
        client.get().uri("/api/tracking/SD123")
                .header("Authorization", "Bearer not-a-jwt")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void requestWithValidTokenPassesFilterAndReachesRouting() {
        String token = com.swiftdispatch.gateway.security.TestTokensAccess.token(SECRET, "alice", "CUSTOMER");
        var status = client.get().uri("/api/notifications")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .returnResult(String.class)
                .getStatus().value();
        // No notification-service instance is registered in this test, so the load balancer
        // answers 503. What matters is that the JWT filter let the request through.
        assertThat(status).isNotEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(status).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
    }

    @Test
    void authRoutesAreOpen() {
        var status = client.post().uri("/auth/login").exchange().returnResult(String.class).getStatus().value();
        assertThat(status).isNotEqualTo(HttpStatus.UNAUTHORIZED.value());
    }
}
