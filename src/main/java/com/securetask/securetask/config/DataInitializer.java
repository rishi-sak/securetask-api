package com.securetask.securetask.config;

import com.securetask.securetask.entity.Role;
import com.securetask.securetask.entity.User;
import com.securetask.securetask.enums.RoleName;
import com.securetask.securetask.repository.RoleRepository;
import com.securetask.securetask.repository.UserRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@Configuration
public class DataInitializer {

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

            // Create admin if not already present
            if (!userRepository.existsByEmail("admin@securetask.com")) {

                Role adminRole = roleRepository
                        .findByName(RoleName.ROLE_ADMIN)
                        .orElseThrow();

                User admin = new User();

                admin.setUsername("admin");
                admin.setEmail("admin@securetask.com");

                // Replace with a securely supplied password
                String adminPassword = System.getenv("ADMIN_PASSWORD");

                if (adminPassword == null || adminPassword.isBlank()) {
                    throw new IllegalStateException(
                            "ADMIN_PASSWORD environment variable is not configured"
                    );
                }
                admin.setPassword(passwordEncoder.encode(adminPassword));

                admin.setRoles(Set.of(adminRole));

                userRepository.save(admin);

                System.out.println("Default admin account created!");
            }
        };
    }
}