package com.epam.gymcrm.actuator;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Métricas de NEGOCIO (gauges): un gauge es un valor que sube y baja y se calcula cuando Prometheus
 * hace "scrape". Aquí consultamos la base de datos en ese momento:
 *   gymcrm_trainees_total, gymcrm_trainers_total, gymcrm_trainings_total, gymcrm_users_active
 *
 * Se registran en el constructor (no con un MeterBinder) para que nada de la infraestructura de JPA
 * dependa de este bean y no se produzcan ciclos al arrancar.
 */
@Component
public class GymInventoryMetrics {
    private static final Logger LOGGER = LoggerFactory.getLogger(GymInventoryMetrics.class);

    private EntityManager entityManager;

    public GymInventoryMetrics(MeterRegistry registry) {
        register(registry, "gymcrm.trainees.total", "Registered trainees", "select count(t) from Trainee t");
        register(registry, "gymcrm.trainers.total", "Registered trainers", "select count(t) from Trainer t");
        register(registry, "gymcrm.trainings.total", "Stored trainings", "select count(t) from Training t");
        register(registry, "gymcrm.users.active", "Active users",
                "select count(u) from User u where u.isActive = true");
    }

    @PersistenceContext
    public void setEntityManager(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    private void register(MeterRegistry registry, String name, String description, String jpql) {
        // strongReference(true): sin ello Micrometer guarda solo una referencia débil a la lambda
        // y el GC podría eliminarla, dejando el gauge en NaN.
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
