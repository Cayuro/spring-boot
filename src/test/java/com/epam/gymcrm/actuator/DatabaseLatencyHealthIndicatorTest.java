package com.epam.gymcrm.actuator;

import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseLatencyHealthIndicatorTest {

    private final DataSource dataSource = mock(DataSource.class);

    @Test
    void upAndNotSlowWhenTheQueryIsFast() throws Exception {
        Connection connection = mock(Connection.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(mock(Statement.class));

        Health health = new DatabaseLatencyHealthIndicator(dataSource, 60_000).health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(false, health.getDetails().get("slow"));
        assertTrue((long) health.getDetails().get("latencyMs") >= 0);
    }

    @Test
    void stillUpButFlaggedSlowWhenThresholdIsExceeded() throws Exception {
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute("SELECT 1")).thenAnswer(invocation -> {
            Thread.sleep(20);
            return true;
        });

        Health health = new DatabaseLatencyHealthIndicator(dataSource, -1).health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(true, health.getDetails().get("slow"));
    }

    @Test
    void downWhenTheDatabaseIsUnreachable() throws Exception {
        when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));

        Health health = new DatabaseLatencyHealthIndicator(dataSource, 500).health();

        assertEquals(Status.DOWN, health.getStatus());
    }
}
