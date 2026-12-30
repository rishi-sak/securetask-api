
package com.securetask.securetask.config;

import com.securetask.securetask.entity.Role;
import com.securetask.securetask.entity.User;
import com.securetask.securetask.enums.RoleName;
import com.securetask.securetask.repository.RoleRepository;
import com.securetask.securetask.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@Configuration
public class DataInitializer {

    private static final Logger log =
            LoggerFactory.getLogger(DataInitializer.class);

    @Value("${app.admin.bootstrap-enabled:false}")
    private boolean bootstrapAdminEnabled;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Bean
    CommandLineRunner initData(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            // Initialize roles
            for (RoleName roleName : RoleName.values()) {
                roleRepository.findByName(roleName)
                        .orElseGet(() ->
                                roleRepository.save(new Role(roleName)));
            }

            // Create admin only when explicitly enabled
            if (!bootstrapAdminEnabled) {
                log.info("Admin bootstrap is disabled.");
                return;
            }

            if (userRepository.existsByEmail("admin@securetask.com")) {
                log.info("Initial admin account already exists.");
                return;
            }

            if (adminPassword == null || adminPassword.isBlank()) {
                throw new IllegalStateException(
                        "ADMIN_PASSWORD is not configured"
                );
            }

            Role adminRole = roleRepository
                    .findByName(RoleName.ROLE_ADMIN)
                    .orElseThrow();

            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@securetask.com");
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRoles(Set.of(adminRole));

            userRepository.save(admin);

            log.info("Initial admin account created successfully.");
        };
    }
}
