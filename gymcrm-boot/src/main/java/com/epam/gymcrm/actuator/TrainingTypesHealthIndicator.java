package com.epam.gymcrm.actuator;

import com.epam.gymcrm.dao.TrainingTypeDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Salud de los DATOS: la API no puede registrar trainers si la tabla training_type (sembrada por la
 * migración V2) está vacía. Aparece en /actuator/health como componente "trainingTypes"
 * (el nombre sale del nombre del bean quitando el sufijo HealthIndicator).
 */
@Component
public class TrainingTypesHealthIndicator implements HealthIndicator {
    private static final Logger LOGGER = LoggerFactory.getLogger(TrainingTypesHealthIndicator.class);

    private final TrainingTypeDao trainingTypeDao;

    public TrainingTypesHealthIndicator(TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = trainingTypeDao;
    }

    @Override
    public Health health() {
        try {
            int total = trainingTypeDao.findAll().size();
            if (total == 0) {
                LOGGER.error("Health check failed: training_type table is empty");
                return Health.down().withDetail("reason", "training_type table is empty").build();
            }
            return Health.up().withDetail("trainingTypes", total).build();
        } catch (RuntimeException ex) {
            LOGGER.error("Health check failed reading training types", ex);
            return Health.down(ex).build();
        }
    }
}
