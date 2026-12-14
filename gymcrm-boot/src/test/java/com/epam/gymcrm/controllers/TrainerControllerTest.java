package com.epam.gymcrm.controllers;

import com.epam.gymcrm.actuator.GymMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.epam.gymcrm.facade.ApplicationFacade;
import com.epam.gymcrm.mapper.TrainerMapper;
import com.epam.gymcrm.mapper.TrainingMapper;
import com.epam.gymcrm.models.Trainee;
import com.epam.gymcrm.models.Trainer;
import com.epam.gymcrm.models.Training;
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
import com.epam.gymcrm.web.CredentialsArgumentResolver;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TrainerControllerTest {

    @Mock
    private ApplicationFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TrainerController controller = new TrainerController(facade, new TrainerMapper(), new TrainingMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(new GymMetrics(new SimpleMeterRegistry())))
                .setCustomArgumentResolvers(new CredentialsArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(TestJson.mapper()))
                .build();
    }

    private String basic(String user, String pass) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
    }

    private Trainer sampleTrainer() {
        User u = new User();
        u.setUserName("Grace.Hopper");
        u.setPassword("secret123");
        u.setFirstName("Grace");
        u.setLastName("Hopper");
        u.setActive(true);
        Trainer tr = new Trainer();
        tr.setUser(u);
        tr.setSpecialization(new TrainingType("STRENGTH"));
        tr.getTrainees().add(sampleTrainee());
        return tr;
    }

    private Trainee sampleTrainee() {
        User u = new User();
        u.setUserName("Ada.Lovelace");
        u.setFirstName("Ada");
        u.setLastName("Lovelace");
        u.setActive(true);
        Trainee t = new Trainee();
        t.setUser(u);
        return t;
    }

    @Test
    void register_returns201AndLocation() throws Exception {
        when(facade.createTrainer(any())).thenReturn(sampleTrainer());

        mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Grace\",\"lastName\":\"Hopper\",\"specialization\":\"STRENGTH\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/trainers/Grace.Hopper"))
                .andExpect(jsonPath("$.username").value("Grace.Hopper"));
    }

    @Test
    void getProfile_returns200() throws Exception {
        when(facade.selectTrainer(new Credentials("Grace.Hopper", "secret123"), "Grace.Hopper"))
                .thenReturn(sampleTrainer());

        mockMvc.perform(get("/api/v1/trainers/Grace.Hopper")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization").value("STRENGTH"))
                .andExpect(jsonPath("$.trainees[0].username").value("Ada.Lovelace"));
    }

    @Test
    void updateProfile_returns200() throws Exception {
        when(facade.updateTrainer(any(), any())).thenReturn(sampleTrainer());

        String body = """
                {
                  "username":"Grace.Hopper",
                  "firstName":"Grace",
                  "lastName":"Hopper",
                  "specialization":"STRENGTH",
                  "isActive":true
                }
                """;
        mockMvc.perform(put("/api/v1/trainers/Grace.Hopper")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Grace.Hopper"));
    }

    @Test
    void updateProfile_returns400WhenBodyUsernameDiffersFromPath() throws Exception {
        String body = """
                {
                  "username":"Other.User",
                  "firstName":"Grace",
                  "lastName":"Hopper",
                  "isActive":true
                }
                """;
        mockMvc.perform(put("/api/v1/trainers/Grace.Hopper")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTrainings_returns200() throws Exception {
        Training tr = new Training();
        tr.setTrainingName("Strength 101");
        tr.setTrainingDate(LocalDate.of(2026, 12, 1));
        tr.setTrainingDuration(60);
        tr.setTrainingType(new TrainingType("STRENGTH"));
        tr.setTrainer(sampleTrainer());
        tr.setTrainee(sampleTrainee());

        when(facade.getTrainerTrainings(any(), eq("Grace.Hopper"), any())).thenReturn(List.of(tr));

        mockMvc.perform(get("/api/v1/trainers/Grace.Hopper/trainings")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].traineeName").value("Ada Lovelace"));
    }

    @Test
    void setActive_returns200() throws Exception {
        mockMvc.perform(patch("/api/v1/trainers/Grace.Hopper/active")
                        .header(HttpHeaders.AUTHORIZATION, basic("Grace.Hopper", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk());

        verify(facade).setTrainerActive(new Credentials("Grace.Hopper", "secret123"), "Grace.Hopper", false);
    }
}
