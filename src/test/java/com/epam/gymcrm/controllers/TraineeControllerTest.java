package com.epam.gymcrm.controllers;

import com.epam.gymcrm.actuator.GymMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.epam.gymcrm.facade.ApplicationFacade;
import com.epam.gymcrm.mapper.TraineeMapper;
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
import com.epam.gymcrm.services.NotFoundException;
import com.epam.gymcrm.web.CredentialsArgumentResolver;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TraineeControllerTest {

    @Mock
    private ApplicationFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        TraineeController controller = new TraineeController(
                facade, new TraineeMapper(), new TrainerMapper(), new TrainingMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(new GymMetrics(new SimpleMeterRegistry())))
                .setCustomArgumentResolvers(new CredentialsArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(TestJson.mapper()))
                .build();
    }

    private String basic(String user, String pass) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
    }

    private Trainee sampleTrainee() {
        User u = new User();
        u.setUserName("Ada.Lovelace");
        u.setPassword("secret123");
        u.setFirstName("Ada");
        u.setLastName("Lovelace");
        u.setActive(true);
        Trainee t = new Trainee();
        t.setUser(u);
        t.setDateOfBirth(LocalDate.of(1995, 5, 10));
        t.setAddress("Main St 123");
        t.getTrainers().add(sampleTrainer(true));
        return t;
    }

    private Trainer sampleTrainer(boolean active) {
        User u = new User();
        u.setUserName("Grace.Hopper");
        u.setFirstName("Grace");
        u.setLastName("Hopper");
        u.setActive(active);
        Trainer tr = new Trainer();
        tr.setUser(u);
        tr.setSpecialization(new TrainingType("STRENGTH"));
        return tr;
    }

    @Test
    void register_returns201AndLocation() throws Exception {
        when(facade.createTrainee(any())).thenReturn(sampleTrainee());

        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ada\",\"lastName\":\"Lovelace\",\"address\":\"Main St 123\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/trainees/Ada.Lovelace"))
                .andExpect(jsonPath("$.username").value("Ada.Lovelace"))
                .andExpect(jsonPath("$.password").value("secret123"));
    }

    @Test
    void getProfile_returns200() throws Exception {
        when(facade.selectTrainee(new Credentials("Ada.Lovelace", "secret123"), "Ada.Lovelace"))
                .thenReturn(sampleTrainee());

        mockMvc.perform(get("/api/v1/trainees/Ada.Lovelace")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ada"))
                .andExpect(jsonPath("$.trainers[0].username").value("Grace.Hopper"));
    }

    @Test
    void getProfile_returns403WhenAccessingOtherUser() throws Exception {
        mockMvc.perform(get("/api/v1/trainees/Other.User")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getProfile_returns404WhenNotFound() throws Exception {
        when(facade.selectTrainee(any(), eq("Ada.Lovelace"))).thenThrow(new NotFoundException("Not found"));

        mockMvc.perform(get("/api/v1/trainees/Ada.Lovelace")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123")))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateProfile_returns200() throws Exception {
        when(facade.updateTrainee(any(), any())).thenReturn(sampleTrainee());

        String body = """
                {
                  "username":"Ada.Lovelace",
                  "firstName":"Ada",
                  "lastName":"Lovelace",
                  "dateOfBirth":"1995-05-10",
                  "address":"Main St 123",
                  "isActive":true
                }
                """;
        mockMvc.perform(put("/api/v1/trainees/Ada.Lovelace")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Ada.Lovelace"));
    }

    @Test
    void updateProfile_returns400WhenBodyUsernameDiffersFromPath() throws Exception {
        String body = """
                {
                  "username":"Other.User",
                  "firstName":"Ada",
                  "lastName":"Lovelace",
                  "isActive":true
                }
                """;
        mockMvc.perform(put("/api/v1/trainees/Ada.Lovelace")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteProfile_returns200() throws Exception {
        mockMvc.perform(delete("/api/v1/trainees/Ada.Lovelace")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123")))
                .andExpect(status().isOk());

        verify(facade).deleteTrainee(new Credentials("Ada.Lovelace", "secret123"), "Ada.Lovelace");
    }

    @Test
    void getUnassignedTrainers_filtersOnlyActive() throws Exception {
        when(facade.getUnassignedTrainers(any(), eq("Ada.Lovelace")))
                .thenReturn(List.of(sampleTrainer(true), sampleTrainer(false)));

        mockMvc.perform(get("/api/v1/trainees/Ada.Lovelace/unassigned-trainers")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void updateTrainers_returns200() throws Exception {
        when(facade.updateTraineeTrainers(any(), eq("Ada.Lovelace"), eq(List.of("Grace.Hopper"))))
                .thenReturn(Set.of(sampleTrainer(true)));

        mockMvc.perform(put("/api/v1/trainees/Ada.Lovelace/trainers")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsernames\":[\"Grace.Hopper\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("Grace.Hopper"));
    }

    @Test
    void getTrainings_returns200() throws Exception {
        Training tr = new Training();
        tr.setTrainingName("Strength 101");
        tr.setTrainingDate(LocalDate.of(2026, 12, 1));
        tr.setTrainingDuration(60);
        tr.setTrainingType(new TrainingType("STRENGTH"));
        tr.setTrainer(sampleTrainer(true));
        tr.setTrainee(sampleTrainee());

        when(facade.getTraineeTrainings(any(), eq("Ada.Lovelace"), any())).thenReturn(List.of(tr));

        mockMvc.perform(get("/api/v1/trainees/Ada.Lovelace/trainings")
                        .param("periodFrom", "2026-12-01")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainingName").value("Strength 101"))
                .andExpect(jsonPath("$[0].trainerName").value("Grace Hopper"));
    }

    @Test
    void setActive_returns200() throws Exception {
        mockMvc.perform(patch("/api/v1/trainees/Ada.Lovelace/active")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk());

        verify(facade).setTraineeActive(new Credentials("Ada.Lovelace", "secret123"), "Ada.Lovelace", false);
    }

    @Test
    void unexpectedError_returns500() throws Exception {
        when(facade.selectTrainee(any(), eq("Ada.Lovelace"))).thenThrow(new RuntimeException("DB down"));

        mockMvc.perform(get("/api/v1/trainees/Ada.Lovelace")
                        .header(HttpHeaders.AUTHORIZATION, basic("Ada.Lovelace", "secret123")))
                .andExpect(status().isInternalServerError());
    }
}
