package com.example.demo.config;

import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    public ApplicationRunner seedAuthUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            seedIfMissing(userRepository, passwordEncoder, "faculty_admin", "faculty@gridpulse.edu", "admin123", Role.ADMIN);
            seedIfMissing(userRepository, passwordEncoder, "facility_mgr", "facility@gridpulse.com", "manager123", Role.FACILITY_MANAGER);
            seedIfMissing(userRepository, passwordEncoder, "student_user", "student@gridpulse.edu", "password123", Role.USER);
            seedIfMissing(userRepository, passwordEncoder, "priya", "priya@gridpulse.com", "password123", Role.USER);
            seedIfMissing(userRepository, passwordEncoder, "rahul", "rahul@gridpulse.com", "password123", Role.USER);
        };
    }

    private void seedIfMissing(UserRepository repo, PasswordEncoder encoder,
                               String username, String email, String rawPassword, Role role) {
        if (!repo.existsByUsername(username) && !repo.existsByEmail(email)) {
            repo.save(new User(username, email, encoder.encode(rawPassword), role));
            log.info("Seeded demo user '{}' with role {}", username, role);
        }
    }
}
