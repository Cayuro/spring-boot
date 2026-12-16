package com.epam.gymcrm.actuator;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Schema health indicator: reports DOWN if any Flyway migration failed or is pending
 * (database schema does not match the deployed code). Exposed as "flywayMigrations" in /actuator/health.
 */
@Component
public class FlywayMigrationsHealthIndicator implements HealthIndicator {
    private static final Logger LOGGER = LoggerFactory.getLogger(FlywayMigrationsHealthIndicator.class);

    private final Flyway flyway;

    public FlywayMigrationsHealthIndicator(Flyway flyway) {
        this.flyway = flyway;
    }

    @Override
    public Health health() {
        try {
            MigrationInfoService info = flyway.info();
            MigrationInfo current = info.current();
            int pending = info.pending().length;
            boolean failed = Arrays.stream(info.all()).anyMatch(m -> m.getState().isFailed());
            Health.Builder builder = (failed || pending > 0) ? Health.down() : Health.up();
            if (failed || pending > 0) {
                LOGGER.error("Flyway unhealthy: failed={}, pending={}", failed, pending);
            }
            return builder
                    .withDetail("currentVersion", current == null ? "none" : current.getVersion().getVersion())
                    .withDetail("pendingMigrations", pending)
                    .withDetail("failedMigrations", failed)
                    .build();
        } catch (RuntimeException ex) {
            LOGGER.error("Health check failed reading Flyway state", ex);
            return Health.down(ex).build();
        }
    }
}
