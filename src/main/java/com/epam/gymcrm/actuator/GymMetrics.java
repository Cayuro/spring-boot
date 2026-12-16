package com.epam.gymcrm.actuator;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Business metrics (counters). Micrometer registers them in Spring Boot's MeterRegistry and
 * micrometer-registry-prometheus exposes them at /actuator/prometheus, e.g.:
 *   gymcrm_profiles_registered_total{type="trainee"} 3.0
 *   gymcrm_auth_failures_total 1.0
 *
 * Counters are created ONCE in the constructor (registering a meter on every call works,
 * but performs a registry lookup each time).
 */
@Component
public class GymMetrics {

    private final Counter traineesRegistered;
    private final Counter trainersRegistered;
    private final Counter trainingsCreated;
    private final Counter authFailures;
    private final Counter forbiddenAccesses;

    public GymMetrics(MeterRegistry registry) {
        this.traineesRegistered = Counter.builder("gymcrm.profiles.registered")
                .description("Profiles created through the API")
                .tag("type", "trainee").register(registry);
        this.trainersRegistered = Counter.builder("gymcrm.profiles.registered")
                .description("Profiles created through the API")
                .tag("type", "trainer").register(registry);
        this.trainingsCreated = Counter.builder("gymcrm.trainings.created")
                .description("Trainings added through the API").register(registry);
        this.authFailures = Counter.builder("gymcrm.auth.failures")
                .description("Requests rejected with 401 (missing or wrong credentials)").register(registry);
        this.forbiddenAccesses = Counter.builder("gymcrm.access.forbidden")
                .description("Requests rejected with 403 (authenticated user touching another profile)")
                .register(registry);
    }

    public void traineeRegistered() {
        traineesRegistered.increment();
    }

    public void trainerRegistered() {
        trainersRegistered.increment();
    }

    public void trainingCreated() {
        trainingsCreated.increment();
    }

    public void authFailed() {
        authFailures.increment();
    }

    public void accessForbidden() {
        forbiddenAccesses.increment();
    }
}
