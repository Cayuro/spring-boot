package com.epam.gymcrm.actuator;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Business metrics (gauges): a gauge is a value that can go up or down and is evaluated when Prometheus
 * scrapes the endpoint. Queries the database on demand:
 *   gymcrm_trainees, gymcrm_trainers, gymcrm_trainings, gymcrm_users_active
 * (No .total suffix because Prometheus reserves _total for Counters.)
 *
 * Registered in the constructor (not via a MeterBinder) so JPA infrastructure does not depend on this
 * bean and no circular dependencies occur at startup.
 */
@Component
public class GymInventoryMetrics {
    private static final Logger LOGGER = LoggerFactory.getLogger(GymInventoryMetrics.class);

    private EntityManager entityManager;

    public GymInventoryMetrics(MeterRegistry registry) {
        register(registry, "gymcrm.trainees", "Registered trainees", "select count(t) from Trainee t");
        register(registry, "gymcrm.trainers", "Registered trainers", "select count(t) from Trainer t");
        register(registry, "gymcrm.trainings", "Stored trainings", "select count(t) from Training t");
        register(registry, "gymcrm.users.active", "Active users",
                "select count(u) from User u where u.isActive = true");
    }

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    private void register(MeterRegistry registry, String name, String description, String jpql) {
        // strongReference(true): without this, Micrometer holds only a weak reference to the lambda
        // and GC could collect it, leaving the gauge at NaN.
        Gauge.builder(name, () -> count(jpql))
                .description(description)
                .strongReference(true)
                .register(registry);
    }

    private double count(String jpql) {
        try {
            return entityManager.createQuery(jpql, Long.class).getSingleResult();
        } catch (RuntimeException ex) {
            LOGGER.warn("Could not compute gauge for query [{}]: {}", jpql, ex.getMessage());
            return Double.NaN;
        }
    }
}
