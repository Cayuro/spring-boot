package com.epam.gymcrm.controllers;

import com.epam.gymcrm.actuator.GymMetrics;
import com.epam.gymcrm.web.ForbiddenException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(new GymMetrics(registry));

    @Test
    void unauthorizedIncrementsTheAuthFailureCounter() {
        var response = handler.handleUnauthorized(new SecurityException("Invalid username or password"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals(1, registry.counter("gymcrm.auth.failures").count());
    }

    @Test
    void forbiddenIncrementsTheForbiddenCounter() {
        var response = handler.handleForbidden(new ForbiddenException("nope"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(1, registry.counter("gymcrm.access.forbidden").count());
    }
}
