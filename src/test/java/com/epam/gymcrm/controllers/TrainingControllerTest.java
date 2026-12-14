package com.epam.gymcrm.controllers;

import com.epam.gymcrm.actuator.GymMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.epam.gymcrm.facade.ApplicationFacade;
import com.epam.gymcrm.mapper.TrainingMapper;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.TrainingType;
import com.epam.gymcrm.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.epam.gymcrm.services.Credentials;
import com.epam.gymcrm.services.NotFoundException;
import com.epam.gymcrm.web.CredentialsArgumentResolver;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainingControllerTest {

    @Mock
    private ApplicationFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainingController(facade, new TrainingMapper()))
                .setControllerAdvice(new GlobalExceptionHandler(new GymMetrics(new SimpleMeterRegistry())))
                .setCustomArgumentResolvers(new CredentialsArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(TestJson.mapper()))
                .build();
    }

    private String basic(String user, String pass) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void getTrainingTypes_returnsList() throws Exception {
        when(facade.getTrainingTypes()).thenReturn(List.of(new TrainingType("STRENGTH"), new TrainingType("YOGA")));

        mockMvc.perform(get("/api/v1/training-types")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "pass")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainingType").value("STRENGTH"))
                .andExpect(jsonPath("$[1].trainingType").value("YOGA"));

        verify(facade).login(new Credentials("Grace.Hopper", "pass"));
    }

    @Test
    void getTrainingTypes_returns401WithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addTraining_returns200() throws Exception {
        User u = new User();
        u.setUserName("Grace.Hopper");
        Trainer trainer = new Trainer();
        trainer.setUser(u);
        trainer.setSpecialization(new TrainingType("STRENGTH"));

        when(facade.selectTrainer(new Credentials("Grace.Hopper", "pass"), "Grace.Hopper")).thenReturn(trainer);

        String body = """
                {
                  "traineeUsername":"Ada.Lovelace",
                  "trainerUsername":"Grace.Hopper",
                  "trainingName":"Strength 101",
                  "trainingDate":"2026-12-06",
                  "trainingDuration":60
                }
                """;
        mockMvc.perform(post("/api/v1/trainings")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        verify(facade).addTraining(eq(new Credentials("Grace.Hopper", "pass")), any());
    }

    @Test
    void addTraining_returns404WhenTraineeMissing() throws Exception {
        User u = new User();
        u.setUserName("Grace.Hopper");
        Trainer trainer = new Trainer();
        trainer.setUser(u);
        trainer.setSpecialization(new TrainingType("STRENGTH"));

        when(facade.selectTrainer(any(), eq("Grace.Hopper"))).thenReturn(trainer);
        when(facade.addTraining(any(), any())).thenThrow(new NotFoundException("Trainee not found"));

        String body = """
                {
                  "traineeUsername":"Ghost.User",
                  "trainerUsername":"Grace.Hopper",
                  "trainingName":"Strength 101",
                  "trainingDate":"2026-12-06",
                  "trainingDuration":60
                }
                """;
        mockMvc.perform(post("/api/v1/trainings")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
    }
}
