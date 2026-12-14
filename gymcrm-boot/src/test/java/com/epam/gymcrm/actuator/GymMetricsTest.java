package com.epam.gymcrm.actuator;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GymMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    @Test
    void countersIncrementIndependently() {
        GymMetrics metrics = new GymMetrics(registry);

        metrics.traineeRegistered();
        metrics.traineeRegistered();
        metrics.trainerRegistered();
        metrics.trainingCreated();
        metrics.authFailed();
        metrics.accessForbidden();

        assertEquals(2, registry.counter("gymcrm.profiles.registered", "type", "trainee").count());
        assertEquals(1, registry.counter("gymcrm.profiles.registered", "type", "trainer").count());
        assertEquals(1, registry.counter("gymcrm.trainings.created").count());
        assertEquals(1, registry.counter("gymcrm.auth.failures").count());
        assertEquals(1, registry.counter("gymcrm.access.forbidden").count());
    }

    @Test
    @SuppressWarnings("unchecked")
    void inventoryGaugesReadFromTheDatabaseOnDemand() {
        EntityManager em = mock(EntityManager.class);
        TypedQuery<Long> query = mock(TypedQuery.class);
        when(em.createQuery(anyString(), org.mockito.ArgumentMatchers.eq(Long.class))).thenReturn(query);
        when(query.getSingleResult()).thenReturn(7L);
        GymInventoryMetrics inventory = new GymInventoryMetrics(registry);
        inventory.setEntityManager(em);

        assertEquals(7.0, registry.get("gymcrm.trainees.total").gauge().value());
        assertEquals(7.0, registry.get("gymcrm.users.active").gauge().value());
    }

    @Test
    void inventoryGaugeIsNaNWhenTheQueryFails() {
        EntityManager em = mock(EntityManager.class);
        when(em.createQuery(anyString(), org.mockito.ArgumentMatchers.eq(Long.class)))
                .thenThrow(new IllegalStateException("boom"));
        GymInventoryMetrics inventory = new GymInventoryMetrics(registry);
        inventory.setEntityManager(em);

        assertTrue(Double.isNaN(registry.get("gymcrm.trainers.total").gauge().value()));
    }
}
