package com.epam.gymcrm.actuator;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationInfoService;
import org.flywaydb.core.api.MigrationState;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FlywayMigrationsHealthIndicatorTest {

    private final Flyway flyway = mock(Flyway.class);
    private final MigrationInfoService info = mock(MigrationInfoService.class);
    private final FlywayMigrationsHealthIndicator indicator = new FlywayMigrationsHealthIndicator(flyway);

    private MigrationInfo migration(String version, MigrationState state) {
        MigrationInfo migration = mock(MigrationInfo.class);
        when(migration.getVersion()).thenReturn(MigrationVersion.fromVersion(version));
        when(migration.getState()).thenReturn(state);
        return migration;
    }

    @Test
    void upWhenEverythingIsApplied() {
        MigrationInfo v1 = migration("1", MigrationState.SUCCESS);
        MigrationInfo v2 = migration("2", MigrationState.SUCCESS);
        when(flyway.info()).thenReturn(info);
        when(info.current()).thenReturn(v2);
        when(info.pending()).thenReturn(new MigrationInfo[0]);
        when(info.all()).thenReturn(new MigrationInfo[]{v1, v2});

        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals("2", health.getDetails().get("currentVersion"));
        assertEquals(0, health.getDetails().get("pendingMigrations"));
    }

    @Test
    void downWhenMigrationsArePending() {
        when(flyway.info()).thenReturn(info);
        when(info.current()).thenReturn(null);
        when(info.pending()).thenReturn(new MigrationInfo[]{mock(MigrationInfo.class)});
        when(info.all()).thenReturn(new MigrationInfo[0]);

        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("none", health.getDetails().get("currentVersion"));
        assertEquals(1, health.getDetails().get("pendingMigrations"));
    }

    @Test
    void downWhenAMigrationFailed() {
        MigrationInfo failed = migration("2", MigrationState.FAILED);
        when(flyway.info()).thenReturn(info);
        when(info.current()).thenReturn(failed);
        when(info.pending()).thenReturn(new MigrationInfo[0]);
        when(info.all()).thenReturn(new MigrationInfo[]{failed});

        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals(true, health.getDetails().get("failedMigrations"));
    }

    @Test
    void downWhenFlywayThrows() {
        when(flyway.info()).thenThrow(new IllegalStateException("no connection"));

        assertEquals(Status.DOWN, indicator.health().getStatus());
    }
}
