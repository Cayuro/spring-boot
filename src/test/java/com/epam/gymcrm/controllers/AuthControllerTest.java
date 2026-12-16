package com.epam.gymcrm.controllers;

import com.epam.gymcrm.actuator.GymMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.epam.gymcrm.facade.ApplicationFacade;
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
import java.util.Base64;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private ApplicationFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(facade))
                .setControllerAdvice(new GlobalExceptionHandler(new GymMetrics(new SimpleMeterRegistry())))
                .setCustomArgumentResolvers(new CredentialsArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(TestJson.mapper()))
                .build();
    }

    private String basic(String user, String pass) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void login_returns200WhenValid() throws Exception {
        mockMvc.perform(get("/api/v1/auth/login")
                        .header(HttpHeaders.AUTHORIZATION, basic("Juanes.Gomez", "pass123")))
                .andExpect(status().isOk());

        verify(facade).login(new Credentials("Juanes.Gomez", "pass123"));
    }

    @Test
    void login_returns401WhenInvalid() throws Exception {
        doThrow(new SecurityException("Invalid")).when(facade).login(any());

        mockMvc.perform(get("/api/v1/auth/login")
                        .header(HttpHeaders.AUTHORIZATION, basic("Juanes.Gomez", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePassword_returns200WhenValid() throws Exception {
        String body = """
                {"username":"Juanes.Gomez","oldPassword":"old","newPassword":"new"}
                """;
        mockMvc.perform(put("/api/v1/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        verify(facade).changePassword(new Credentials("Juanes.Gomez", "old"), "new");
    }

    @Test
    void changePassword_returns400WhenMissingFields() throws Exception {
        mockMvc.perform(put("/api/v1/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
