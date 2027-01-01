package com.securetask.securetask.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class CustomHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {

        boolean serviceAvailable = true;

        if (serviceAvailable) {
            return Health.up()
                    .withDetail("service", "SecureTask Internal Service")
                    .withDetail("message", "Service is running")
                    .build();
        }

        return Health.down()
                .withDetail("service", "SecureTask Internal Service")
                .withDetail("message", "Service is unavailable")
                .build();
    }
}