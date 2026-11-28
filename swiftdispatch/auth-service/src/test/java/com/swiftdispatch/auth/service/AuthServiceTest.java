package com.swiftdispatch.auth.service;

import com.swiftdispatch.auth.dto.LoginRequest;
import com.swiftdispatch.auth.dto.RegisterRequest;
import com.swiftdispatch.auth.model.AppUser;
import com.swiftdispatch.auth.model.Role;
import com.swiftdispatch.auth.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private AppUserRepository repo;
    private PasswordEncoder encoder;
    private AuthService service;

    @BeforeEach
    void setUp() {
        repo = mock(AppUserRepository.class);
        encoder = new BCryptPasswordEncoder(4);
        JwtService jwt = new JwtService("unit-test-secret-key-that-is-long-enough-for-hs256", 60_000);
        service = new AuthService(repo, encoder, jwt);
        when(repo.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void registerCreatesCustomerWithHashedPassword() {
        when(repo.existsByUsernameIgnoreCase("alice")).thenReturn(false);

        var response = service.register(new RegisterRequest("alice", "secret1", "Alice", "a@example.com", "999"));

        assertThat(response.role()).isEqualTo("CUSTOMER");
        assertThat(response.token()).isNotBlank();
        verify(repo).save(argThat(u -> !u.getPasswordHash().equals("secret1")
                && encoder.matches("secret1", u.getPasswordHash())));
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(repo.existsByUsernameIgnoreCase("alice")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("alice", "secret1", "A", "a@example.com", null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already taken");
        verify(repo, never()).save(any());
    }

    @Test
    void loginSucceedsWithCorrectPassword() {
        AppUser user = new AppUser("bob", encoder.encode("pw1234"), "Bob", "b@example.com", null, Role.ADMIN);
        when(repo.findByUsernameIgnoreCase("bob")).thenReturn(Optional.of(user));

        var response = service.login(new LoginRequest("bob", "pw1234"));

        assertThat(response.username()).isEqualTo("bob");
        assertThat(response.role()).isEqualTo("ADMIN");
    }

    @Test
    void loginFailsWithWrongPassword() {
        AppUser user = new AppUser("bob", encoder.encode("pw1234"), "Bob", "b@example.com", null, Role.CUSTOMER);
        when(repo.findByUsernameIgnoreCase("bob")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new LoginRequest("bob", "wrong")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Invalid username or password");
    }
}
