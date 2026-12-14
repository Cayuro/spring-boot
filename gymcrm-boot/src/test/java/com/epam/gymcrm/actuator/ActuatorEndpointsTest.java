package com.epam.gymcrm.actuator;

import com.epam.gymcrm.facade.ApplicationFacade;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.User;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * @AutoConfigureObservability: por defecto @SpringBootTest desactiva la exportación de métricas
 * (usa un registro en memoria); con esta anotación el endpoint /actuator/prometheus sí existe.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability
@ActiveProfiles("test")
class ActuatorEndpointsTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MeterRegistry registry;
    @Autowired
    private ApplicationFacade facade;

    @Test
    void healthIsUpAndIncludesTheCustomIndicators() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.trainingTypes.status").value("UP"))
                .andExpect(jsonPath("$.components.flywayMigrations.status").value("UP"))
                .andExpect(jsonPath("$.components.databaseLatency.status").value("UP"))
                .andExpect(jsonPath("$.components.trainingTypes.details.trainingTypes").isNumber());
    }

    @Test
    void livenessAndReadinessProbesAreExposed() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    @Test
    void prometheusEndpointExposesCustomMetrics() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("gymcrm_profiles_registered_total")))
                .andExpect(content().string(containsString("gymcrm_trainees_total")))
                .andExpect(content().string(containsString("application=\"gym-crm\"")));
    }

    @Test
    void metricsEndpointListsCustomMeters() throws Exception {
        mockMvc.perform(get("/actuator/metrics"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("gymcrm.auth.failures")));
    }

    @Test
    @Transactional
    void registrationCounterAndInventoryGaugeReflectNewData() {
        double countersBefore = registry.counter("gymcrm.profiles.registered", "type", "trainee").count();
        double gaugeBefore = registry.get("gymcrm.trainees.total").gauge().value();

        User user = new User();
        user.setFirstName("Metric");
        user.setLastName("Check");
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        facade.createTrainee(trainee);

        assertEquals(countersBefore + 1, registry.counter("gymcrm.profiles.registered", "type", "trainee").count());
        assertTrue(registry.get("gymcrm.trainees.total").gauge().value() >= gaugeBefore);
        assertTrue(registry.get("gymcrm.users.active").gauge().value() >= 0);
        assertTrue(registry.get("gymcrm.trainers.total").gauge().value() >= 0);
        assertTrue(registry.get("gymcrm.trainings.total").gauge().value() >= 0);
    }
}
