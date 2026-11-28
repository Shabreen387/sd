package com.swiftdispatch.auth.config;

import com.swiftdispatch.auth.model.AppUser;
import com.swiftdispatch.auth.model.Role;
import com.swiftdispatch.auth.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Seeds a dispatcher (admin) account and a demo customer for first-run convenience. */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public DataSeeder(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        seed("admin", "admin123", "SwiftDispatch Control Room", "ops@swiftdispatch.example", Role.ADMIN);
        seed("demo", "demo123", "Demo Customer", "demo@swiftdispatch.example", Role.CUSTOMER);
    }

    private void seed(String username, String password, String name, String email, Role role) {
        if (!users.existsByUsernameIgnoreCase(username)) {
            users.save(new AppUser(username, encoder.encode(password), name, email, null, role));
            log.info("Seeded {} user '{}'", role, username);
        }
    }
}
