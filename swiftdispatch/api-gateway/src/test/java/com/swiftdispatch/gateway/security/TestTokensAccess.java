package com.swiftdispatch.gateway.security;

/** Public bridge so tests in other packages can mint tokens. */
public final class TestTokensAccess {
    private TestTokensAccess() {
    }

    public static String token(String secret, String user, String role) {
        return TestTokens.create(secret, user, role, 60_000);
    }
}
