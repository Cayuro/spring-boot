package com.epam.gymcrm.actuator;

import com.epam.gymcrm.dao.TrainingTypeDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Data health indicator: the API cannot register trainers if the training_type table (seeded by
 * migration V2) is empty. Exposed in /actuator/health as "trainingTypes"
 * (derived from the bean name without the HealthIndicator suffix).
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
