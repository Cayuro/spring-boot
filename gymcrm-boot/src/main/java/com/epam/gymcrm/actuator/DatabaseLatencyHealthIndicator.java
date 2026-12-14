package com.epam.gymcrm.actuator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Database latency health indicator: executes SELECT 1 and measures round-trip time.
 * Stays UP with "slow": true and a WARN log if latency exceeds the threshold so a slow DB
 * does not evict the instance from the load balancer; reports DOWN only if unreachable.
 */
@Component
public class DatabaseLatencyHealthIndicator implements HealthIndicator {
    private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseLatencyHealthIndicator.class);

    private final DataSource dataSource;
    private final long thresholdMs;

    public DatabaseLatencyHealthIndicator(DataSource dataSource,
                                          @Value("${gymcrm.health.db-latency-threshold-ms:500}") long thresholdMs) {
        this.dataSource = dataSource;
        this.thresholdMs = thresholdMs;
    }

    @Override
    public Health health() {
        long start = System.nanoTime();
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("SELECT 1");
        } catch (SQLException ex) {
            LOGGER.error("Health check failed: database not reachable", ex);
            return Health.down(ex).build();
        }
        long latencyMs = (System.nanoTime() - start) / 1_000_000;
        boolean slow = latencyMs > thresholdMs;
        if (slow) {
            LOGGER.warn("Database latency {} ms exceeds threshold {} ms", latencyMs, thresholdMs);
        }
        return Health.up()
                .withDetail("latencyMs", latencyMs)
                .withDetail("thresholdMs", thresholdMs)
                .withDetail("slow", slow)
                .build();
    }
}
