
package com.securetask.securetask.config;

import com.securetask.securetask.entity.Role;
import com.securetask.securetask.enums.RoleName;
import com.securetask.securetask.repository.RoleRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initRoles(RoleRepository roleRepository) {

        return args -> {

            for (RoleName roleName : RoleName.values()) {

                if (roleRepository.findByName(roleName).isEmpty()) {

                    roleRepository.save(new Role(roleName));

                    System.out.println(roleName + " created");
                }
            }
        };
    }
}
