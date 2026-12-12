package com.kavya.triage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the three demo accounts on startup if they do not exist yet.
 * Passwords come from ADMIN_PASSWORD / AGENT_PASSWORD / USER_PASSWORD env
 * vars; the documented demo defaults let recruiters try the live demo.
 * Change them via env vars for any real deployment.
 */
@Component
public class UserSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(UserSeeder.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final String adminPassword;
    private final String agentPassword;
    private final String userPassword;

    public UserSeeder(AppUserRepository users, PasswordEncoder encoder,
                      @Value("${app.demo.admin-password:admin123}") String adminPassword,
                      @Value("${app.demo.agent-password:agent123}") String agentPassword,
                      @Value("${app.demo.user-password:user123}") String userPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
        this.agentPassword = agentPassword;
        this.userPassword = userPassword;
    }

    @Override
    public void run(String... args) {
        seed("admin", adminPassword, AppUserEntity.Role.ADMIN);
        seed("agent", agentPassword, AppUserEntity.Role.AGENT);
        seed("user", userPassword, AppUserEntity.Role.USER);
    }

    private void seed(String username, String password, AppUserEntity.Role role) {
        if (!users.existsByUsername(username)) {
            users.save(new AppUserEntity(username, encoder.encode(password), role));
            log.info("Seeded demo account '{}' with role {}", username, role);
        }
    }
}
