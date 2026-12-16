package com.epam.gymcrm.config;

import com.epam.gymcrm.web.TransactionIdFilter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full Spring MVC stack (without Tomcat) loaded by Boot: filters, CORS, Jackson from application.yml, and GlobalExceptionHandler. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void unknownUrlReturnsJsonErrorBody() throws Exception {
        mockMvc.perform(get("/non-existent"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void transactionIdFilterIsRegisteredAutomatically() throws Exception {
        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(header().exists(TransactionIdFilter.HEADER));
    }

    @Test
    void protectedEndpointWithoutCredentialsReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.transactionId").exists());
    }

    @Test
    void corsPreflightIsAllowed() throws Exception {
        mockMvc.perform(options("/api/v1/trainees")
                        .header("Origin", "http://example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }

    @Test
    void unknownJsonPropertyIsRejectedBecauseOfSpringJacksonConfig() throws Exception {
        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Juanes\",\"lastName\":\"Gomez\",\"surprise\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("surprise")));
    }

    @Test
    @Transactional // MockMvc runs on the same thread: the INSERT rolls back when the test finishes
    void registrationEndToEndReturns201() throws Exception {
        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Web\",\"lastName\":\"Config\",\"dateOfBirth\":\"1990-01-02\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.username").exists())
                .andExpect(jsonPath("$.password").exists());
    }

    @Test
    void wrongHttpMethodReturns405AndWrongMediaTypeReturns415() throws Exception {
        mockMvc.perform(post("/api/v1/training-types"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void getAndUpdateProfiles_loadLazyAssociationsOutsideTransaction() throws Exception {
        MvcResult traineeReg = mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Lazy\",\"lastName\":\"Trainee\",\"address\":\"Main St\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists(TransactionIdFilter.HEADER))
                .andReturn();
        JsonNode traineeJson = objectMapper.readTree(traineeReg.getResponse().getContentAsString());
        String traineeUser = traineeJson.get("username").asText();
        String traineePass = traineeJson.get("password").asText();
        String traineeAuth = basic(traineeUser, traineePass);

        MvcResult trainerReg = mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Lazy\",\"lastName\":\"Trainer\",\"specialization\":\"STRENGTH\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode trainerJson = objectMapper.readTree(trainerReg.getResponse().getContentAsString());
        String trainerUser = trainerJson.get("username").asText();
        String trainerPass = trainerJson.get("password").asText();
        String trainerAuth = basic(trainerUser, trainerPass);

        mockMvc.perform(put("/api/v1/trainees/" + traineeUser + "/trainers")
                        .header(HttpHeaders.AUTHORIZATION, traineeAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsernames\":[\"" + trainerUser + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value(trainerUser));

        mockMvc.perform(get("/api/v1/trainees/" + traineeUser)
                        .header(HttpHeaders.AUTHORIZATION, traineeAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(traineeUser))
                .andExpect(jsonPath("$.trainers[0].username").value(trainerUser))
                .andExpect(jsonPath("$.trainers[0].specialization").value("STRENGTH"));

        mockMvc.perform(put("/api/v1/trainees/" + traineeUser)
                        .header(HttpHeaders.AUTHORIZATION, traineeAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + traineeUser + "\",\"firstName\":\"Lazy\",\"lastName\":\"Updated\",\"address\":\"New St\",\"isActive\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Updated"))
                .andExpect(jsonPath("$.isActive").value(false))
                .andExpect(jsonPath("$.trainers[0].username").value(trainerUser));

        mockMvc.perform(patch("/api/v1/trainees/" + traineeUser + "/active")
                        .header(HttpHeaders.AUTHORIZATION, traineeAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/trainers/" + trainerUser)
                        .header(HttpHeaders.AUTHORIZATION, trainerAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(trainerUser))
                .andExpect(jsonPath("$.trainees[0].username").value(traineeUser));

        mockMvc.perform(put("/api/v1/trainers/" + trainerUser)
                        .header(HttpHeaders.AUTHORIZATION, trainerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + trainerUser + "\",\"firstName\":\"Lazy\",\"lastName\":\"Coach\",\"specialization\":\"YOGA\",\"isActive\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Coach"))
                .andExpect(jsonPath("$.specialization").value("STRENGTH"))
                .andExpect(jsonPath("$.isActive").value(false))
                .andExpect(jsonPath("$.trainees[0].username").value(traineeUser));

        mockMvc.perform(delete("/api/v1/trainees/" + traineeUser)
                        .header(HttpHeaders.AUTHORIZATION, traineeAuth))
                .andExpect(status().isOk());
    }

    private static String basic(String user, String pass) {
        return "Basic " + Base64.getEncoder()
                .encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
    }
}
