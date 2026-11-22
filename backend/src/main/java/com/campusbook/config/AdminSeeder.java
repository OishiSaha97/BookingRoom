package com.campusbook.config;

import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import com.campusbook.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final Clock clock;

    public AdminSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AppProperties appProperties,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        AppProperties.Admin adminConfig = appProperties.getAdmin();
        if (!StringUtils.hasText(adminConfig.getEmail()) || !StringUtils.hasText(adminConfig.getPassword())) {
            log.warn("No admin account exists and app.admin.email/password are not configured; skipping admin seeding.");
            return;
        }

        String normalizedEmail = adminConfig.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.warn("Configured admin email already exists in database; skipping admin seeding.");
            return;
        }

        String fullName = StringUtils.hasText(adminConfig.getFullName())
                ? adminConfig.getFullName().trim()
                : "CampusBook Admin";

        User admin = new User(
                normalizedEmail,
                passwordEncoder.encode(adminConfig.getPassword()),
                fullName,
                Role.ADMIN,
                true,
                LocalDateTime.now(clock)
        );
        userRepository.save(admin);
        log.info("Seeded initial ADMIN account: {}", normalizedEmail);
    }
}
